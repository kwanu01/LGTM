import ai.LlmClient;
import ai.LlmFinder;
import ai.LocalLlmClient;
import ai.Pack;
import ai.PackLlmClient;
import ai.StubLlmClient;
import core.GameConfig;
import core.GameEngine;
import core.GameLog;
import io.CareerLog;
import io.ConsoleSetup;
import io.InputSource;
import io.ScannerInputSource;
import java.io.Console;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Random;
import java.util.Scanner;
import model.Lang;
import ui.PlainScreen;
import ui.Screen;
import ui.TerminalRenderer;

/**
 * LGTM 실행. 인자: --offline(미리 써 둔 지원자만) --stub(모델 없이 기본 대사) --plain(줄 단위 화면, Scanner 입력) --seed N --config 경로
 */
public final class Main {
    private Main() {}

    /** 타이틀에서 고른 언어를 적어 두는 파일. 기록(lgtm.log, career.log)과 같은 폴더에 둔다. */
    static final Path LANG_FILE = Path.of("lgtm.lang");

    public static void main(String[] args) {
        Lang.set(Lang.load(LANG_FILE));
        boolean stub = false, plain = false, offline = false;
        Long seed = null;
        Path config = null;
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--stub" -> stub = true;
                    case "--offline" -> offline = true;
                    case "--plain" -> plain = true;
                    case "--seed" -> seed = Long.parseLong(args[++i]);
                    case "--config" -> config = Path.of(args[++i]);
                    case "--help", "-h" -> {
                        usage();
                        return;
                    }
                    default -> throw new IllegalArgumentException(args[i]);
                }
            }
        } catch (RuntimeException e) {
            System.err.println(Lang.t("알 수 없는 인자: ", "Unknown argument: ") + e.getMessage());
            usage();
            System.exit(2);
        }

        GameConfig cfg;
        try {
            cfg = GameConfig.load(config != null ? config : findConfig(), System.getenv());
        } catch (IOException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }
        if (offline) cfg = cfg.withApi(GameConfig.Api.OFFLINE);
        GameLog.open(Path.of("lgtm.log"));
        GameLog.write("start api=" + cfg.api() + " model=" + cfg.model() + " url=" + cfg.ollamaUrl() + " stub=" + stub + " seed=" + seed
            + " lang=" + Lang.now().code);

        LlmClient llm = stub ? new StubLlmClient() : connect(cfg);

        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        boolean tty = interactive();
        boolean terminal = !plain && tty;
        // Windows 콘솔은 창 종류(PowerShell·cmd 창, Windows Terminal)와 상관없이 직접 UTF-8·화면 제어 문자로 맞춘다.
        Optional<ConsoleSetup> win = windows && tty ? ConsoleSetup.windows() : Optional.empty();
        Charset charset = win.isPresent() || !(windows && tty) ? StandardCharsets.UTF_8 : System.console().charset();
        var out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, charset);
        var scanner = new Scanner(System.in, charset);

        // 어느 터미널이든 전체 화면 + 줄 입력이다. 한글 조합과 입력 글자 표시는 터미널이 하고, 문장은 Return 한 번에 Scanner 로 읽는다.
        Screen screen;
        InputSource input = new ScannerInputSource(scanner, out);
        if (terminal && win.isPresent() && win.get().vt()) {
            // Windows 콘솔(PowerShell·cmd 창, Windows Terminal): 창 크기는 콘솔에서 바로 읽는다.
            ConsoleSetup w = win.get();
            w.fullScreen();
            screen = new TerminalRenderer(out, () -> {
                int[] s = w.size();
                return s[0] > 0 && s[1] > 0 ? s : new int[] {100, 30};
            });
        } else if (terminal && windows && win.isEmpty()
                   && (System.getenv("WT_SESSION") != null || System.getenv("TERM") != null)) {
            // JDK 21이라 콘솔 모듈을 못 쓸 때: 화면 제어 문자를 아는 터미널에서만 전체 화면.
            screen = new TerminalRenderer(out, () -> new int[] {100, 30});
        } else if (terminal && !windows && !"dumb".equals(System.getenv("TERM"))) {
            // Mac·Linux 터미널: 창 크기는 stty 로 읽는다.
            screen = new TerminalRenderer(out, ConsoleSetup::ttySize);
        } else {
            screen = new PlainScreen(out, !tty);
        }
        GameLog.write("console windows=" + windows + " tty=" + tty + " setup=" + win.isPresent()
            + " vt=" + win.map(ConsoleSetup::vt).orElse(false) + " screen=" + screen.getClass().getSimpleName()
            + win.map(w -> " size=" + w.size()[0] + "x" + w.size()[1]).orElse(""));

        Runnable restore = screen::close;
        var hook = new Thread(() -> {
            restore.run();
            win.ifPresent(ConsoleSetup::restore);
        }, "lgtm-restore");
        Runtime.getRuntime().addShutdownHook(hook);

        var engine = new GameEngine(screen, input, llm, seed == null ? new Random() : new Random(seed),
            new CareerLog(Path.of("career.log")), seed == null, LANG_FILE);
        try {
            try {
                engine.run();
            } finally {
                restore.run();
            }
            // 콘솔 코드 페이지를 돌리기 전에 찍어야 한글이 깨지지 않는다.
            if (engine.stats().rounds() > 0) out.println(System.lineSeparator() + "LGTM  " + engine.stats().summary());
            out.flush();
        } finally {
            win.ifPresent(ConsoleSetup::restore);
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException ignored) {
            }
        }
    }

    /**
     * 붙을 로컬 LLM 을 찾는다(LlmFinder). 미리 써 둔 지원자 묶음이 있으면 그 위에 얹어, LLM 이 없거나 게임 중에 끊기면 묶음의 지원자가 면접을 본다.
     * 묶음도 없으면(직접 빌드했는데 묶음 파일이 빠진 경우) 기본 대사로 돈다.
     */
    private static LlmClient connect(GameConfig cfg) {
        var found = LlmFinder.find(cfg);
        LlmClient live = found.api().map(api -> (LlmClient) new LocalLlmClient(cfg, api)).orElse(null);
        found.api().ifPresent(api -> GameLog.write("llm " + api.name() + " " + api.model()));
        Pack ko = Pack.load(Lang.KO), en = Pack.load(Lang.EN);
        GameLog.write("pack ko=" + ko.entries().size() + " en=" + en.entries().size());
        if (ko.isEmpty() && en.isEmpty()) return live != null ? live : new StubLlmClient();
        return new PackLlmClient(java.util.Map.of(Lang.KO, ko, Lang.EN, en), live, found.text());
    }

    /** 실제 터미널인가. JDK 22부터는 파이프여도 Console 이 있으므로 isTerminal() 을 확인한다. */
    private static boolean interactive() {
        Console c = System.console();
        if (c == null) return false;
        try {
            return (boolean) Console.class.getMethod("isTerminal").invoke(c);
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    /** 현재 폴더의 lgtm.properties, 없으면 JAR 옆. 둘 다 없으면 기본값. */
    private static Path findConfig() {
        Path here = Path.of("lgtm.properties");
        if (Files.isRegularFile(here)) return here;
        try {
            Path jar = Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path dir = Files.isDirectory(jar) ? jar : jar.getParent();
            if (dir != null && Files.isRegularFile(dir.resolve("lgtm.properties"))) return dir.resolve("lgtm.properties");
        } catch (URISyntaxException | RuntimeException ignored) {
        }
        return null;
    }

    private static void usage() {
        if (Lang.en()) {
            System.out.println("""
                java -jar LGTM.jar [--offline] [--plain] [--seed N] [--config path]
                  --offline play with the pre-written applicants, without a local LLM
                  --plain   print line by line instead of full screen (Scanner input)
                  --seed N  fix the applicant mix from the tables, without model generation
                  --config  settings file (default: lgtm.properties)
                  --stub    play with built-in lines, without a model (for tests)
                The local LLM is chosen with llm.api in lgtm.properties (auto, ollama, openai, offline).
                The environment variables LGTM_LLM_API, LGTM_OLLAMA_URL, LGTM_MODEL, LGTM_OPENAI_URL, LGTM_OPENAI_MODEL override the file.
                The language is chosen on the title screen (1 한국어, 2 English) and remembered in lgtm.lang.""");
            return;
        }
        System.out.println("""
            java -jar LGTM.jar [--offline] [--plain] [--seed N] [--config 경로]
              --offline 로컬 LLM 없이 미리 써 둔 지원자로 진행
              --plain   전체 화면 대신 줄 단위로 출력 (Scanner 입력)
              --seed N  모델 생성 없이 표에서 지원자 조합을 고정
              --config  설정 파일 (기본: lgtm.properties)
              --stub    모델 없이 기본 대사로 진행 (검사용)
            로컬 LLM은 lgtm.properties 의 llm.api(auto, ollama, openai, offline)로 고릅니다.
            환경 변수 LGTM_LLM_API, LGTM_OLLAMA_URL, LGTM_MODEL, LGTM_OPENAI_URL, LGTM_OPENAI_MODEL 이 설정 파일보다 우선합니다.
            언어는 타이틀에서 고르고(1 한국어, 2 English) lgtm.lang 에 적어 둡니다.""");
    }
}
