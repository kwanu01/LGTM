package core;

import ai.LlmClient;
import ai.MoveClassifier;
import ai.StoryWriter;
import data.EpilogueText;
import data.MoveWords;
import io.CareerLog;
import io.InputSource;
import io.InterviewerReview;
import io.ReportRenderer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import model.Interviewee;
import model.IntervieweeFactory;
import model.Lang;
import model.NamePool;
import model.ScenarioPool;
import ui.Cells;
import ui.Glyphs;
import ui.Screen;

/**
 * 라운드 루프와 화면 전환 (문서 03 §5). 타이틀 → 배정 → 지원자 A·B·C → 선발 → 90일 보고서 → 다음 라운드.
 * 별도 명령어는 없다. 면접 종료와 선발은 문장으로 하고, 빈 Enter 는 턴을 쓰지 않는다.
 */
public final class GameEngine {
    // 역슬래시는 한글 글꼴의 Windows 콘솔에서 원화 기호로 보이므로 쓰지 않는다.
    static final List<String> ART = List.of(
        " _         _____    _______    __   __ ",
        "| |       |  ___|  |__   __|  |  |_|  |",
        "| |       | |  _      | |     |       |",
        "| |___    | |_| |     | |     |  | |  |",
        "|_____|   |_____|     |_|     |__| |__|");
    static final String ENTER = "[Enter]";

    /** 타이틀의 이름, 도움말 2줄, 언어 줄. */
    static List<String> titleLines() {
        return List.of(
            "Looks Good To Me",
            "",
            Lang.t("지원자 세 명을 차례로 면접하고 한 명을 뽑습니다.",
                   "Interview three applicants, one at a time, and hire one."),
            Lang.t("면접을 일찍 끝내려면 \"수고하셨습니다\". 게임을 끝내려면 Ctrl+C.",
                   "To end an interview early, say \"Thank you for your time\". Ctrl+C quits."),
            "",
            languageLine());
    }

    /**
     * 언어 줄(2026-12-07 사용자 선택 B안): "> 1 한국어     2 English". 고른 언어 앞에 ">"가 붙고, 1·2를 치면 바뀐다.
     * 표시가 붙지 않은 쪽에도 두 칸을 비워 두어 어느 언어든 줄의 폭과 자리가 같다.
     */
    static String languageLine() {
        return mark(Lang.KO) + "1 " + Lang.KO.label + "   " + mark(Lang.EN) + "2 " + Lang.EN.label;
    }

    private static String mark(Lang l) { return Lang.now() == l ? "> " : "  "; }

    /** 타이틀에서 친 말이 언어를 고르는 말이면 그 언어: "1", "2", "ko", "en", "한국어", "English". 아니면 null. */
    static Lang languageChoice(String raw) {
        String t = raw.strip();
        if (t.equals("1")) return Lang.KO;
        if (t.equals("2")) return Lang.EN;
        return Lang.parse(t);
    }

    /** 면접관이 질문을 치는 줄의 머리. 화면의 대화 기록과 같은 말이다. */
    static String playerPrompt() { return Lang.t("면접관 >", "You >"); }
    private static final long EXIT_PAUSE_MS = 1400;

    private final Screen screen;
    private final InputSource input;
    private final LlmClient llm;
    private final Random rng;
    private final CareerLog career;
    private final RunStats stats = new RunStats();
    private final ScenarioPool pool;
    private final IntervieweeFactory factory = new IntervieweeFactory();
    /** 모델이 지원자를 새로 쓰는가. --seed 로 조합을 고정했으면 표만 쓴다. */
    private final boolean generate;
    /** 다음 면접 준비. 타이틀과 보고서 화면을 보는 동안 뒤에서 지원자를 만든다. */
    private Casting next;
    /** 직전 면접의 3인. 다음 지원자를 쓸 때 이름·경력·자기소개가 되풀이되지 않게 넘긴다. */
    private List<Interviewee> previous = List.of();
    /** 진행 막대가 어림하는 한 사람 생성 시간. 판마다 실제로 걸린 평균으로 고친다. */
    private long applicantMs = GameConfig.APPLICANT_GUESS_MS;
    /** 타이틀에서 고른 언어를 적어 두는 파일(lgtm.lang). null 이면 적지 않는다(검사). */
    private final Path langFile;

    public GameEngine(Screen screen, InputSource input, LlmClient llm, Random rng, CareerLog career) {
        this(screen, input, llm, rng, career, true);
    }

    public GameEngine(Screen screen, InputSource input, LlmClient llm, Random rng, CareerLog career, boolean generate) {
        this(screen, input, llm, rng, career, generate, null);
    }

    public GameEngine(Screen screen, InputSource input, LlmClient llm, Random rng, CareerLog career, boolean generate,
                      Path langFile) {
        this.langFile = langFile;
        this.screen = screen;
        this.input = input;
        this.llm = llm;
        this.rng = rng;
        this.career = career;
        this.pool = new ScenarioPool(data.ScenarioData.ALL, career.lastFirstScenario().orElse(null));
        this.generate = generate;
    }

    public RunStats stats() { return stats; }

    /** 입력이 끝날 때(EOF)까지 라운드를 반복한다. */
    public void run() {
        llm.warmUp();
        next = cast(1);
        if (!title()) return;
        while (true) {
            var c = next;
            next = null;
            if (!playRound(c)) return;
        }
    }

    /**
     * 타이틀. 빈 Enter 로 시작하고, 1·2(또는 ko·en)를 치면 언어를 바꿔 다시 그린다.
     * 언어를 바꾸면 고른 언어를 적어 두고, 뒤에서 쓰던 첫 면접 지원자는 버리고 그 언어로 다시 쓴다. 입력이 끝났으면 false.
     */
    private boolean title() {
        while (true) {
            screen.title(ART, titleLines());
            Optional<String> in = screen.ask(ENTER, input);
            if (in.isEmpty()) return false;
            String text = in.get().strip();
            if (text.isEmpty()) return true;
            Lang chosen = languageChoice(text);
            if (chosen == null || chosen == Lang.now()) continue;
            Lang.set(chosen);
            Lang.save(langFile, chosen);
            GameLog.write("lang " + chosen.code);
            next.cancel();
            next = cast(1);
        }
    }

    private Casting cast(int number) {
        return Casting.start(number, pool, factory, rng, llm, generate, previous);
    }

    /** 한 라운드. 입력이 끝나면 false. */
    boolean playRound(Casting c) {
        if (!brief(c)) return false;
        var people = people(c);
        previous = people;
        var round = Round.of(c.number(), c.scenario(), people, rng);
        screen.round(round);
        for (int i = 0; i < round.sessions().size(); i++)
            if (!interview(round, i)) return false;
        var pick = choose(round);
        return pick.isPresent() && report(round, pick.get());
    }

    /** 지원자 생성이 아직이면 사람별 진행 막대를 띄우고 최대 CASTING_WAIT_MS 기다린다. */
    private List<Interviewee> people(Casting c) {
        boolean waited = !c.ready();
        long until = System.currentTimeMillis() + GameConfig.CASTING_WAIT_MS;
        while (!c.ready() && System.currentTimeMillis() < until) {
            screen.loading(c.loading(applicantMs));
            c.await(GameConfig.LOADING_FRAME_MS);
        }
        var people = c.lineup(1);
        if (waited) {
            screen.loading(c.loading(applicantMs));
            screen.pause(GameConfig.LOADING_DONE_MS);
        }
        c.averageMs().ifPresent(ms -> applicantMs = ms);
        return people;
    }

    private boolean brief(Casting c) {
        var sc = c.scenario();
        var lines = new ArrayList<String>();
        lines.add(sc.title());
        lines.add(Lang.t("정원 1명, 지원자 " + c.size() + "명", "1 opening, " + c.size() + " applicants"));
        lines.add("─".repeat(56));
        lines.add(Lang.t("공고 요구 조건", "Requirements in the posting"));
        for (int k = 0; k < sc.posting().size(); k++) lines.add("  " + (k + 1) + ". " + sc.posting().get(k));
        lines.add("");
        String order = String.join(", ", c.codes());
        lines.add(Lang.t("지원자 " + order + " 순서로 들어옵니다. 한 사람에게 " + GameConfig.TURNS_PER_APPLICANT + "번 물을 수 있습니다.",
                         "Applicants " + order + " come in that order. You can ask each of them "
                         + GameConfig.TURNS_PER_APPLICANT + " questions."));
        screen.round(null);   // 머리줄에 직전 면접의 배경이 남지 않게 한다.
        screen.page(Lang.t("── 면접 배정 ", "── Assignment ") + "─".repeat(44), lines);
        return screen.ask(ENTER, input).isPresent();
    }

    private static String codes(Round round) {
        return String.join(", ", round.sessions().stream().map(s -> s.who().code()).toList());
    }

    /** 지원자 한 명. 입력이 끝나면 false. */
    boolean interview(Round round, int i) {
        var s = round.sessions().get(i);
        var who = s.who();
        screen.interview(round, i);
        if (i == 0) screen.stage(round.scenario().roomLine());
        screen.stage(Lang.t("지원자 " + who.code() + " " + who.name() + subject(who.name()) + " 들어와 앉는다.",
                            "Applicant " + who.code() + ", " + who.name() + ", comes in and sits down."));
        screen.player(InterviewSession.greeting());
        screen.thinking(true);
        String hello;
        try {
            hello = s.greet(llm);
        } finally {
            screen.thinking(false);
        }
        screen.applicant(hello);
        llm.takeNotice().ifPresent(screen::notice);
        while (!s.ended()) {
            Optional<String> in = screen.ask(playerPrompt(), input);
            if (in.isEmpty()) return false;
            String text = in.get().strip();
            if (text.isEmpty()) continue;           // 빈 Enter 는 턴을 쓰지 않는다.
            screen.player(text);
            if (MoveClassifier.isClosing(text)) {
                s.endByInterviewer();
                break;
            }
            screen.thinking(true);
            TurnResult r;
            try {
                r = s.take(text, llm);
            } finally {
                screen.thinking(false);
            }
            screen.applicant(r.line());
            if (r.stateChanged()) screen.stage(r.state().stageLine());
            if (r.tell() != null) screen.stage(r.tell());
            llm.takeNotice().ifPresent(screen::notice);
            screen.refresh();
        }
        screen.stage(exitLine(s));
        screen.refresh();
        screen.pause(EXIT_PAUSE_MS);
        return true;
    }

    static String exitLine(InterviewSession s) {
        String name = s.who().name(), first = s.who().speaker();
        return switch (s.end()) {
            case WALKOUT -> s.endReason() + Lang.t(" 문이 닫힌다.", " The door closes.");
            case INTERVIEWER -> Lang.t(name + subject(name) + " 인사하고 나간다.", first + " says goodbye and leaves.");
            default -> Lang.t("[면접 종료] " + name + subject(name) + " 일어나 인사하고 나간다.",
                              "[Interview over] " + first + " stands up, says goodbye, and leaves.");
        };
    }

    /** 선발. 입력이 끝나면 empty. */
    Optional<Integer> choose(Round round) {
        var lines = new ArrayList<String>();
        for (var s : round.sessions()) lines.add(card(s));
        lines.add("");
        lines.add(Lang.t("누구를 채용합니까?  ", "Who do you hire?  ") + codes(round).replace(", ", " / "));
        screen.page(Lang.t("── 최종 선발  TO 1 ", "── Final decision  1 opening ") + "─".repeat(Lang.pick(46, 40)), lines);
        while (true) {
            Optional<String> in = screen.ask(Lang.t("선발 >", "Hire >"), input);
            if (in.isEmpty()) return Optional.empty();
            int pick = parsePick(in.get(), round);
            if (pick < 0) continue;
            var who = round.sessions().get(pick).who();
            String question = Lang.t(who.code() + " " + who.name() + object(who.name()) + " 채용합니다. 확정? [y/n] >",
                                     "Hire " + who.code() + " " + who.name() + "? [y/n] >");
            while (true) {
                Optional<String> answer = screen.ask(question, input);
                if (answer.isEmpty()) return Optional.empty();
                String a = answer.get().strip();
                if (MoveWords.YES.matcher(a).matches()) return Optional.of(pick);
                if (MoveWords.NO.matcher(a).matches()) break;
            }
        }
    }

    /** 선발 카드: 플레이어가 면접에서 실제로 본 것만 싣는다. */
    static String card(InterviewSession s) {
        var who = s.who();
        // 화면에서 바뀔 문자(가운뎃점 등)를 먼저 바꿔 두어야 칸이 맞는다.
        String head = Lang.t(who.code() + "  " + who.name() + " " + who.age() + "세", who.code() + "  " + who.name() + ", " + who.age());
        return pad(head, Lang.pick(16, 24)) + Cells.clip(Glyphs.plain(who.resume().slot1Career()), 60);
    }

    private static String pad(String s, int width) {
        return s + " ".repeat(Math.max(1, width - Cells.width(s)));
    }

    /** "B", "b로 하겠습니다", "김도윤" 모두 받는다. 못 알아들으면 -1. */
    static int parsePick(String raw, Round round) {
        String t = raw.strip();
        if (t.isEmpty()) return -1;
        var sessions = round.sessions();
        String first = t.substring(0, 1).toUpperCase();
        boolean letterOnly = t.length() == 1 || !Character.isLetter(t.charAt(1)) || t.charAt(1) >= 0xAC00;
        for (int i = 0; i < sessions.size(); i++)
            if (letterOnly && sessions.get(i).who().code().equals(first)) return i;
        for (int i = 0; i < sessions.size(); i++)
            if (t.contains(sessions.get(i).who().name())) return i;
        // 영어 이름은 이름(first name)만 쳐도 받는다.
        String lower = t.toLowerCase(java.util.Locale.ROOT);
        for (int i = 0; i < sessions.size(); i++) {
            String name = sessions.get(i).who().name();
            if (name.indexOf(' ') > 0 && Lang.has(lower, NamePool.given(name))) return i;
        }
        return -1;
    }

    /** 90일 보고서. 한 줄 평에만 LLM 을 한 번 쓴다. */
    boolean report(Round round, int pick) {
        var sel = Selection.of(round, pick);
        var renderer = ReportRenderer.forTone(round.scenario().tone());
        screen.page("", List.of(Lang.t("90일이 지났습니다. 기록을 모으는 중입니다...", "90 days have passed. Gathering the records...")));
        // 90일 이야기는 모델 호출 한 번으로 한 줄 평까지 쓴다. 못 쓰면 미리 쓴 문장과 한 줄 평 호출로 돌아간다.
        var story = StoryWriter.plan(sel, rng).flatMap(p -> llm.story(sel, p));
        story.ifPresent(sel::story);
        if (story.isPresent() && !story.get().comment().isBlank()) {
            sel.comment(story.get().comment());
        } else {
            var events = ReportRenderer.hireEvents(sel).stream().map(EpilogueText.Line::text).toList();
            sel.comment(llm.comment(sel.facts(events, ReportRenderer.rejectedNote(sel)), sel.grade()).orElse(""));
        }
        career.append(sel);
        stats.add(sel);
        next = cast(round.number() + 1);      // 보고서를 읽는 동안 다음 지원자를 만든다.
        if (!pages(renderer.heading(round), renderer.blocks(round, sel), ENTER + Lang.t(" 면접 복기", " Interview review")))
            return false;
        return pages(InterviewerReview.heading(), InterviewerReview.blocks(sel), ENTER + Lang.t(" 다음 면접", " Next interview"));
    }

    /**
     * 블록을 창에 들어가는 만큼 묶어 쪽으로 보인다. 쪽 사이에는 "[Enter] 다음 페이지"를, 마지막 쪽에서는 last 를 묻는다.
     * 한 블록이 창보다 길면 그 블록만 한 쪽에 싣는다(아래가 잘린다). 입력이 끝났으면 false.
     */
    boolean pages(String heading, List<List<String>> blocks, String last) {
        var pages = paginate(screen, heading, blocks);
        for (int k = 0; k < pages.size(); k++) {
            screen.page(heading, pages.get(k));
            boolean end = k == pages.size() - 1;
            if (screen.ask(end ? last : ENTER + Lang.t(" 다음 페이지", " Next page"), input).isEmpty()) return false;
        }
        return true;
    }

    /** 블록을 앞에서부터 한 쪽에 들어가는 만큼 묶는다. 줄 출력 화면은 늘 한 쪽이다. */
    public static List<List<String>> paginate(Screen screen, String heading, List<List<String>> blocks) {
        var pages = new ArrayList<List<String>>();
        var page = new ArrayList<String>();
        for (var block : blocks) {
            var joined = new ArrayList<>(page);
            joined.addAll(block);
            if (!page.isEmpty() && !screen.fits(heading, joined)) {
                pages.add(List.copyOf(page));
                page = new ArrayList<>(block);
            } else {
                page = joined;
            }
        }
        pages.add(List.copyOf(page));
        return pages;
    }

    static String subject(String name) { return EpilogueText.hasBatchim(name) ? "이" : "가"; }

    static String object(String name) { return EpilogueText.hasBatchim(name) ? "을" : "를"; }
}
