package ui;

import core.InterviewSession;
import core.Round;
import io.InputSource;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import model.Lang;

/**
 * 창을 채우는 전체 화면 (문서 03 §4는 100×30 고정). 바뀐 줄만 다시 쓰고, 기다리는 동안에는 포트레이트 프레임만 바뀐다.
 * 입력은 줄 입력이다. 터미널이 입력 중인 글자를 직접 찍고, 이 화면은 커서를 입력 줄에 놓기만 한다.
 */
public final class TerminalRenderer implements Screen {
    private static final long TICK_MS = 500, PROBE_MS = 1000;

    private enum Mode { BLANK, TITLE, PAGE, INTERVIEW }

    private final PrintStream out;
    private final Supplier<int[]> size;
    private final DialoguePane dialogue = new DialoguePane();
    private final PromptLine prompt = new PromptLine();
    private final Thread ticker;

    private Layout layout;
    private Mode mode = Mode.BLANK;
    private List<String> art = List.of(), lines = List.of();
    private String heading = "";
    private Round round;
    private int index;
    private boolean thinking, fullRedraw = true, closed;
    private int frame;
    private String[] previous = new String[0];

    /** size 는 {열, 행}. 좁으면 좁은 배치로 그린다. */
    public TerminalRenderer(PrintStream out, Supplier<int[]> size) {
        this.out = out;
        this.size = size;
        int[] s = size.get();
        layout = Layout.fit(s[0], s[1]);
        out.print(Ansi.ALT_SCREEN_ON + Ansi.PLAIN + Ansi.CLEAR + Ansi.HIDE_CURSOR);
        out.flush();
        ticker = Thread.ofPlatform().daemon().name("lgtm-ticker").start(this::tick);
    }

    // ---- Screen ----

    @Override
    public synchronized void title(List<String> art, List<String> lines) {
        mode = Mode.TITLE;
        this.art = art.stream().map(Glyphs::plain).toList();
        this.lines = lines.stream().map(Glyphs::plain).toList();
        render();
    }

    @Override
    public synchronized void page(String heading, List<String> lines) {
        mode = Mode.PAGE;
        this.heading = Glyphs.plain(heading);
        this.lines = lines.stream().map(Glyphs::plain).toList();
        render();
    }

    /** pageRows 와 같은 방식으로 접었을 때 본문 칸(창 높이 − 5)에 들어가는가. 위아래 여백 줄은 넘칠 때 빠지므로 세지 않는다. */
    @Override
    public synchronized boolean fits(String heading, List<String> lines) {
        int in = layout.inner();
        int rows = heading.isEmpty() ? 0 : 1;
        for (String l : lines) {
            String plain = Glyphs.plain(l);
            rows += rule(plain) ? 1 : hangWrap("  " + plain, in).size();
        }
        return rows <= layout.height() - 5;
    }

    @Override
    public synchronized void loading(Loading progress) {
        // 바뀐 줄만 다시 그리므로 막대 줄만 새로 찍힌다. 창 크기가 바뀌면 다음 장면에서 막대 폭이 따라온다.
        page("", progress.lines(Loading.barWidth(layout.inner())));
    }

    @Override
    public synchronized void interview(Round round, int index) {
        if (round != this.round) dialogue.clear();
        this.round = round;
        this.index = index;
        mode = Mode.INTERVIEW;
        render();
    }

    @Override
    public synchronized void round(Round round) {
        this.round = round;
        this.index = 0;
        dialogue.clear();
    }

    @Override
    public synchronized void stage(String text) { add(DialoguePane.Kind.STAGE, null, text); }

    @Override
    public synchronized void applicant(String text) {
        add(DialoguePane.Kind.APPLICANT, session() == null ? "" : session().who().speaker(), text);
    }

    @Override
    public synchronized void player(String text) { add(DialoguePane.Kind.PLAYER, null, text); }

    @Override
    public synchronized void notice(String text) { add(DialoguePane.Kind.NOTICE, null, text); }

    private void add(DialoguePane.Kind kind, String speaker, String text) {
        dialogue.add(kind, speaker, Glyphs.plain(text));
        render();
    }

    @Override
    public synchronized void thinking(boolean on) {
        thinking = on;
        frame = 0;
        render();
    }

    @Override
    public synchronized void refresh() {
        render();
    }

    @Override
    public Optional<String> ask(String label, InputSource in) {
        synchronized (this) {
            prompt.open(Glyphs.plain(label));
            render();
        }
        Optional<String> line = in.readLine("");
        synchronized (this) {
            prompt.closeInput();
            // 터미널이 글자를 직접 찍고 줄을 내렸으므로 화면 전체를 다시 그린다.
            fullRedraw = true;
            render();
        }
        return line;
    }

    @Override
    public void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        synchronized (this) {
            if (closed) return;
            closed = true;
        }
        ticker.interrupt();
        out.print(Ansi.RESET + Ansi.SHOW_CURSOR + Ansi.ALT_SCREEN_OFF);
        out.flush();
    }

    /** 검사용: 지금 화면의 줄들(제어 문자 제거). */
    public synchronized List<String> snapshot() {
        return frameRows().stream().map(Ansi::strip).toList();
    }

    /** 검사용: 지금 배치의 틀 폭. */
    public synchronized int frameWidth() { return layout.width(); }

    // ---- 그리기 ----

    private InterviewSession session() {
        return round == null ? null : round.sessions().get(index);
    }

    private void tick() {
        long lastProbe = 0;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(TICK_MS);
            } catch (InterruptedException e) {
                return;
            }
            int[] probed = null;
            long now = System.currentTimeMillis();
            if (now - lastProbe >= PROBE_MS) {
                lastProbe = now;
                probed = size.get();
            }
            synchronized (this) {
                if (closed) return;
                boolean resized = false, dirty = false;
                if (probed != null && probed[0] > 0 && probed[1] > 0) {
                    var next = Layout.fit(probed[0], probed[1]);
                    if (!next.equals(layout)) {
                        layout = next;
                        fullRedraw = true;
                        resized = true;
                    }
                }
                if (thinking) {
                    frame++;
                    dirty = true;
                }
                // 줄 입력 중에는 콘솔이 글자를 찍고 있으므로 창 크기가 바뀐 때만 다시 그리고 커서를 입력 줄로 돌린다.
                if (resized || dirty && !prompt.active()) render();
            }
        }
    }

    private void render() {
        if (closed) return;
        List<String> rows = frameRows();
        var f = new StringBuilder();
        if (fullRedraw || previous.length != rows.size()) {
            f.append(Ansi.PLAIN).append(Ansi.CLEAR);
            previous = new String[rows.size()];
            fullRedraw = false;
        }
        String margin = " ".repeat(layout.marginLeft());
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).equals(previous[i])) continue;
            // 줄 끝의 공백 한 칸은 비워 둔 마지막 열이다. 오른쪽 테두리의 획이 이 칸에 그려진다.
            f.append(Ansi.at(layout.marginTop() + i + 1, 1)).append(Ansi.PLAIN).append(Ansi.ESC).append("2K")
                .append(margin).append(rows.get(i)).append(' ');
            previous[i] = rows.get(i);
        }
        if (prompt.active() && mode != Mode.BLANK) {
            int row = layout.marginTop() + rows.size() - 1;      // 입력 줄은 아래 테두리 바로 위
            int col = layout.marginLeft() + 2 + prompt.caret(layout.inner() - 2) + 1;
            f.append(Ansi.at(row, col)).append(Ansi.SHOW_CURSOR);
        } else {
            f.append(Ansi.HIDE_CURSOR);
        }
        out.print(f);
        out.flush();
    }

    private List<String> frameRows() {
        return switch (mode) {
            case BLANK -> List.of();
            case TITLE -> titleRows();
            case PAGE -> pageRows();
            case INTERVIEW -> interviewRows();
        };
    }

    private String top() { return "┌" + Row.repeat("─", layout.inner()) + "┐"; }

    private String bottom() { return "└" + Row.repeat("─", layout.inner()) + "┘"; }

    private String full(String text, Style style) {
        return new Row().add("│").cell(text, layout.inner(), style).add("│").toString();
    }

    private String promptRow() {
        int in = layout.inner();
        String text = prompt.active() ? prompt.text(in - 2) : "";
        return new Row().add("│ ").cell(text, in - 2).add(" │").toString();
    }

    private String header(String right) {
        int in = layout.inner();
        String middle = round == null ? "" : Glyphs.plain(round.scenario().title());
        int rightWidth = Math.min(24, Math.max(0, in - 8 - 20));
        return new Row().add("│").cell(" LGTM", 8, Style.BOLD).cell(middle, in - 8 - rightWidth)
            .cell(right, rightWidth).add("│").toString();
    }

    private List<String> titleRows() {
        int in = layout.inner();
        var body = new ArrayList<DialoguePane.Line>();
        for (String a : art) body.add(new DialoguePane.Line(center(a, in), Style.BOLD));
        body.add(new DialoguePane.Line("", Style.PLAIN));
        for (String l : lines) body.add(new DialoguePane.Line(center(l, in), Style.PLAIN));
        int bodyRows = layout.height() - 3;
        int topPad = Math.max(0, (bodyRows - body.size()) / 2);
        var rows = new ArrayList<String>();
        rows.add(top());
        for (int i = 0; i < bodyRows; i++) {
            int k = i - topPad;
            var l = k >= 0 && k < body.size() ? body.get(k) : new DialoguePane.Line("", Style.PLAIN);
            rows.add(full(l.text(), l.style()));
        }
        rows.add(promptRow());
        rows.add(bottom());
        return rows;
    }

    private List<String> pageRows() {
        int in = layout.inner();
        int bodyRows = layout.height() - 5;
        var body = new ArrayList<DialoguePane.Line>();
        boolean roomy = lines.size() + 3 <= bodyRows;
        if (roomy) body.add(new DialoguePane.Line("", Style.PLAIN));
        if (!heading.isEmpty()) body.add(new DialoguePane.Line("  " + heading, Style.BOLD));
        if (roomy) body.add(new DialoguePane.Line("", Style.PLAIN));
        for (String l : lines) {
            if (rule(l)) body.add(new DialoguePane.Line("  " + l, Style.DIM));
            else for (String w : hangWrap("  " + l, in)) body.add(new DialoguePane.Line(w, Style.PLAIN));
        }
        var rows = new ArrayList<String>();
        rows.add(top());
        rows.add(header(""));
        rows.add("├" + Row.repeat("─", in) + "┤");
        for (int i = 0; i < bodyRows; i++) {
            var l = i < body.size() ? body.get(i) : new DialoguePane.Line("", Style.PLAIN);
            rows.add(full(l.text(), l.style()));
        }
        rows.add(promptRow());
        rows.add(bottom());
        return rows;
    }

    private static final java.util.regex.Pattern LABEL = java.util.regex.Pattern.compile("^\\s*\\S+\\s{2,}");

    /**
     * 창보다 긴 쪽 글을 내어쓰기로 접는다. 둘째 줄부터는 "3주차  " 같은 시점 칸 뒤에, 없으면 들여쓴 자리에 맞춘다.
     * 좁은 창(80칸)에서 보고서 문장이 오른쪽에서 잘리지 않게 한다.
     */
    static List<String> hangWrap(String row, int width) {
        if (ConsoleCells.width(row) <= width) return List.of(row);
        var m = LABEL.matcher(row);
        int lead = row.length() - row.stripLeading().length();
        int hang = m.find() ? ConsoleCells.width(m.group()) : lead + 2;
        if (hang > width / 2) hang = lead;
        var out = new ArrayList<String>();
        String first = ConsoleCells.wrapDialogue(row, width).getFirst();
        out.add(first);
        String rest = row.substring(first.length()).strip();
        for (String w : ConsoleCells.wrapDialogue(rest, Math.max(1, width - hang))) out.add(" ".repeat(hang) + w);
        return out;
    }

    private static boolean rule(String line) {
        String t = line.strip();
        return !t.isEmpty() && t.chars().allMatch(c -> c == '─' || c == '═');
    }

    private List<String> interviewRows() {
        var s = session();
        int in = layout.inner(), left = layout.left(), right = layout.right();
        var rows = new ArrayList<String>();
        rows.add(top());
        rows.add(header(Lang.t("TO 1   남은 질문 ", "Questions left ") + Math.max(0, s.turnsLeft())));
        rows.add("├" + Row.repeat("─", left) + "┬" + Row.repeat("─", right) + "┤");
        var l = leftPane(s);
        var r = rightPane(s);
        int art = layout.narrow() ? 0 : ART_COLUMN;
        for (int i = 0; i < layout.upper(); i++) {
            var a = i < l.size() ? l.get(i) : new PaneLine("", "", Style.PLAIN);
            var b = i < r.size() ? r.get(i) : new DialoguePane.Line("", Style.PLAIN);
            rows.add(new Row().add("│").cell(a.art(), art).cell(a.info(), left - art, a.style()).add("│")
                .cell(b.text(), right, b.style()).add("│").toString());
        }
        rows.add("├" + Row.repeat("─", left) + "┴" + Row.repeat("─", right) + "┤");
        int talk = layout.dialogue();
        var said = dialogue.lines(in - 2, talk - 1, thinking ? s.who().speaker() : null);
        rows.add(full("", Style.PLAIN));
        for (int i = 0; i < talk - 1; i++) {
            var line = i < said.size() ? said.get(i) : new DialoguePane.Line("", Style.PLAIN);
            rows.add(new Row().add("│ ").cell(line.text(), in - 2, line.style()).add(" │").toString());
        }
        rows.add(promptRow());
        rows.add(bottom());
        return rows;
    }

    /** 왼쪽 칸 한 줄: 얼굴 그림과 그 옆 글자. 좁은 화면에서는 글자 칸 하나에 위아래로 쌓는다. */
    private record PaneLine(String art, String info, Style style) {}

    /** 큰 화면에서 얼굴 그림이 차지하는 칸(여백 3 + 그림 17 + 여백 3). */
    private static final int ART_COLUMN = 3 + Portrait.WIDTH + 3;

    private List<PaneLine> leftPane(InterviewSession s) {
        var who = s.who();
        boolean small = layout.narrow();
        var people = round.sessions().stream().map(InterviewSession::who).toList();
        var face = Portrait.draw(Portrait.look(people, index), s.state(), thinking ? frame : 0, small);
        String name = who.nameAge();
        var out = new ArrayList<PaneLine>();
        if (small) {
            int w = layout.left();
            for (String f : face) out.add(new PaneLine("", center(f, w), Style.PLAIN));
            out.add(new PaneLine("", center(who.code() + " " + name, w), Style.BOLD));
            return out;
        }
        out.add(new PaneLine("", "", Style.PLAIN));
        for (int i = 0; i < face.size(); i++) {
            boolean nameRow = i == 3;
            out.add(new PaneLine("   " + face.get(i), nameRow ? name : "", nameRow ? Style.BOLD : Style.PLAIN));
        }
        return out;
    }

    private List<DialoguePane.Line> rightPane(InterviewSession s) {
        boolean small = layout.narrow();
        int w = layout.right();
        var posting = round.scenario().posting();
        var out = new ArrayList<DialoguePane.Line>();
        out.add(new DialoguePane.Line(Lang.t(" 요구 조건", " Requirements"), Style.BOLD));
        for (int k = 0; k < posting.size(); k++)
            out.add(new DialoguePane.Line(fit("  " + (k + 1) + ". " + Glyphs.plain(posting.get(k)), w), Style.PLAIN));
        if (!small) out.add(new DialoguePane.Line(" " + Row.repeat("─", w - 2), Style.DIM));
        out.add(new DialoguePane.Line(Lang.t(" 이력서", " Resume"), Style.BOLD));
        for (String line : s.who().resume().lines()) out.add(new DialoguePane.Line(fit("   - " + Glyphs.plain(line), w), Style.PLAIN));
        // 좁은 화면에서는 지원자 번호를 왼쪽 이름 줄로 옮기고 요구 조건 3개를 모두 보인다.
        if (!small) {
            out.add(new DialoguePane.Line(" " + Row.repeat("─", w - 2), Style.DIM));
            out.add(new DialoguePane.Line(Lang.t("  지원자 ", "  Applicant ") + s.who().code() + " / " + round.sessions().size(), Style.PLAIN));
        }
        return out;
    }

    /** 칸이 모자라면 끝을 ".."으로 줄인다. */
    private static String fit(String text, int width) {
        if (ConsoleCells.width(text) <= width) return text;
        return ConsoleCells.clip(text, Math.max(0, width - 2)) + "..";
    }

    private static String center(String text, int width) {
        int pad = Math.max(0, (width - ConsoleCells.width(text)) / 2);
        return " ".repeat(pad) + text;
    }
}
