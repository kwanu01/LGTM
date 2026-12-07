package ui;

import core.InterviewSession;
import core.Round;
import io.InputSource;
import java.io.PrintStream;
import java.util.List;
import java.util.Optional;
import model.Lang;

/**
 * 줄 단위 출력 (--plain, 파이프, 화면 제어가 안 되는 콘솔). Scanner 입력과 짝을 이룬다.
 * 대화 기록이 위로 쌓이므로 로그로 읽기에도 좋다.
 */
public final class PlainScreen implements Screen {
    private final PrintStream out;
    private final boolean echoInput;
    private Round round;
    private int index;
    private String lastTyped;
    private int shownTurns = -1;
    /** 줄 출력에서 마지막으로 알린 받은 사람 수. 대기가 끝나면 -1 로 돌린다. */
    private long shownReceived = -1;

    /** echoInput: 입력이 터미널이 아니라(파이프·파일) 친 문장이 화면에 남지 않을 때 대신 찍는다. */
    public PlainScreen(PrintStream out, boolean echoInput) {
        this.out = out;
        this.echoInput = echoInput;
    }

    @Override
    public void title(List<String> art, List<String> lines) {
        art.forEach(a -> out.println(Glyphs.plain(a)));
        out.println();
        lines.forEach(l -> out.println(Glyphs.plain(l)));
        out.flush();
    }

    @Override
    public void page(String heading, List<String> lines) {
        out.println();
        if (!heading.isEmpty()) out.println(Glyphs.plain(heading));
        lines.forEach(l -> out.println(Glyphs.plain(l)));
        out.flush();
    }

    /** 줄 출력은 막대를 다시 그릴 수 없으므로 받은 사람 수가 바뀔 때만 한 줄씩 찍는다. */
    @Override
    public void loading(Loading progress) {
        long got = progress.received();
        if (got == shownReceived) return;
        if (shownReceived < 0) out.println();
        int all = progress.items().size();
        out.println(progress.finished() ? Lang.t("지원자 서류를 모두 받았습니다", "All applicant files received") + " (" + all + "/" + all + ")"
                                        : Lang.t("지원자 서류를 받는 중입니다", "Receiving applicant files") + " (" + got + "/" + all + ")");
        out.flush();
        shownReceived = progress.finished() ? -1 : got;
    }

    @Override
    public void interview(Round round, int index) {
        this.round = round;
        this.index = index;
        var s = session();
        var who = s.who();
        out.println();
        out.println("── " + Lang.t("지원자 ", "Applicant ") + who.code() + " / " + round.sessions().size() + "  " + who.nameAge() + " ──");
        out.println(Lang.t("이력서", "Resume"));
        var resume = who.resume().lines();
        for (int i = 0; i < resume.size(); i++) out.println("  " + (i + 1) + ". " + Glyphs.plain(resume.get(i)));
        shownTurns = s.turnsLeft();
        out.flush();
    }

    private InterviewSession session() { return round.sessions().get(index); }

    @Override
    public void stage(String text) { line("  " + text); }

    @Override
    public void applicant(String text) { line(DialoguePane.padLabel(session().who().speaker()) + text); }

    @Override
    public void player(String text) {
        // 방금 직접 친 문장은 이미 화면에 있다. 자동으로 건넨 말(입장 인사)만 찍는다.
        if (text.equals(lastTyped)) {
            lastTyped = null;
            return;
        }
        line(DialoguePane.padLabel(DialoguePane.playerLabel()) + text);
    }

    @Override
    public void notice(String text) { line("- " + text); }

    @Override
    public void thinking(boolean on) {}

    @Override
    public void refresh() {
        if (round == null) return;
        var s = session();
        if (s.turnsLeft() == shownTurns) return;
        shownTurns = s.turnsLeft();
        line(" ".repeat(DialoguePane.LABEL) + Lang.t("남은 질문 ", "Questions left ") + s.turnsLeft());
    }

    @Override
    public Optional<String> ask(String label, InputSource in) {
        // 면접관 줄은 지원자 대사와 같은 칸에서 시작하도록 이름표 폭을 맞춘다.
        var line = in.readLine(DialoguePane.playerLabel().equals(label) ? DialoguePane.padLabel(label) : Glyphs.plain(label) + " ");
        if (echoInput) out.println(line.orElse(""));
        lastTyped = line.map(String::strip).orElse(null);
        return line;
    }

    @Override
    public void pause(long millis) {}

    @Override
    public void close() { out.flush(); }

    private void line(String s) {
        out.println(Glyphs.plain(s));
        out.flush();
    }
}
