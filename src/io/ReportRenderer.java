package io;

import ai.AttitudeState;
import core.Grade;
import core.InterviewSession;
import core.Round;
import core.Selection;
import core.WorkMetrics;
import data.EpilogueText;
import data.EpilogueText.Line;
import data.StoryData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Lang;
import model.Tone;
import ui.Cells;

/**
 * 90일 보고서의 틀 (문서 03 §3-7). 서식은 하위 클래스가 정한다. 사건 문장은 모델이 쓴 90일 이야기가 있으면 그 문장을,
 * 없으면 모델이 쓴 지원자의 보고서 문장이나 EpilogueText 표를 쓴다.
 * 머리말 → [1] 채용자 → [2] 근무 지표 → [3] 뽑지 않은 사람들 → [4] 등급 순서는 blocks() 가 고정한다. 화면은 블록 단위로 쪽을 나눈다.
 */
public abstract class ReportRenderer {
    protected static final int RULE = 72;

    public static ReportRenderer forTone(Tone tone) {
        return tone == Tone.MUNDANE ? new PerformanceReportRenderer() : new AuditReportRenderer();
    }

    /** 보고서 제목 한 줄(화면 맨 위 굵은 줄). */
    public abstract String heading(Round round);

    /** 쪽을 나눌 수 있는 블록들. 머리말은 [1] 과 붙어 다닌다. 블록 끝에는 구분선이 붙는다(마지막 블록 제외). */
    public final List<List<String>> blocks(Round round, Selection sel) {
        var out = new ArrayList<List<String>>();
        out.add(header(round, sel).concat(hireeBlock(round, sel)).concat(rule() + "\n").lines().toList());
        out.add(metricsBlock(sel).concat(rule() + "\n").lines().toList());
        out.add(rejectedBlock(round, sel).lines().toList());
        out.add(gradeBlock(sel).lines().toList());
        return out;
    }

    public final String render(Round round, Selection sel) {
        var b = new StringBuilder();
        for (var block : blocks(round, sel)) for (String l : block) b.append(l).append('\n');
        return b.toString();
    }

    protected abstract String header(Round r, Selection s);

    protected abstract String hireeBlock(Round r, Selection s);

    protected abstract String gradeBlock(Selection s);

    /** 채용자의 90일 근무 지표 표. 보통 신입의 값을 아래 줄에 두어 비교하게 한다. 입사를 거절했으면 기록이 없다고 적는다. */
    protected String metricsBlock(Selection s) {
        var m = s.metrics();
        if (m == null) return Lang.t(" [2] 근무 지표  입사하지 않아 기록이 없습니다.\n", " [2] Work metrics  No record: the job was never started.\n");
        var tone = s.scenario().tone();
        var labels = WorkMetrics.labels(tone);
        var units = WorkMetrics.units(tone);
        int labelWidth = Lang.pick(METRIC_LABEL, METRIC_LABEL_EN), column = Lang.pick(METRIC_COLUMN, METRIC_COLUMN_EN);
        var b = new StringBuilder(Lang.t(" [2] 근무 지표 (90일)\n", " [2] Work metrics (90 days)\n"));
        var head = new StringBuilder("     " + cell("", labelWidth));
        for (String l : labels) head.append(cell(l, column));
        b.append(head.toString().stripTrailing()).append('\n');
        b.append(metricRow(Lang.t("채용자", "New hire"), m, units, labelWidth, column)).append('\n');
        b.append(metricRow(Lang.t("보통 신입", "Typical new hire"), WorkMetrics.USUAL, units, labelWidth, column)).append('\n');
        return b.toString();
    }

    static final int METRIC_LABEL = 12, METRIC_COLUMN = 11;
    /** 영어판 표 칸: "Typical new hire" 16자, 기밀 배경의 "Missed reports" 14자가 들어가게 넓힌다. */
    static final int METRIC_LABEL_EN = 18, METRIC_COLUMN_EN = 16;

    private static String metricRow(String label, WorkMetrics m, List<String> units, int labelWidth, int column) {
        var b = new StringBuilder("     " + cell(label, labelWidth));
        var values = m.values();
        for (int k = 0; k < values.size(); k++) b.append(cell(values.get(k) + units.get(k), column));
        return b.toString().stripTrailing();
    }

    private static String cell(String s, int width) { return s + " ".repeat(Math.max(1, width - Cells.width(s))); }

    /** 뽑지 않은 사람들 (문서 02 §9-4). 사람마다 이름과 역할, 그 아래 90일 이야기 3줄(또는 미리 쓴 근황 1줄). */
    protected String rejectedBlock(Round r, Selection s) {
        var b = new StringBuilder(Lang.t(" [3] 뽑지 않은 사람들\n", " [3] The people you didn't hire\n"));
        for (String line : rejectedLines(s)) b.append("     ").append(line).append('\n');
        b.append(rule()).append('\n');
        return b.toString();
    }

    /** 뽑지 않은 사람들 블록의 줄(앞 들여쓰기 제외). 사람마다 "A 이름  역할" 한 줄과 시점이 붙은 이야기 줄. */
    public static List<String> rejectedLines(Selection s) {
        var tone = s.scenario().tone();
        var out = new ArrayList<String>();
        var rejected = s.rejected();
        var fallback = s.story() == null ? fallbackElsewhere(s) : List.<String>of();
        var labels = StoryData.elsewhereLabels(tone);
        for (int k = 0; k < rejected.size(); k++) {
            var who = rejected.get(k).who();
            out.add(who.code() + " " + who.name() + "  " + who.role().label());
            if (s.story() == null) {
                out.add("  " + fallback.get(k));
                continue;
            }
            var three = s.story().rejected().get(k);
            for (int j = 0; j < three.size(); j++) {
                String label = labels.get(Math.min(j, labels.size() - 1));
                out.add("  " + label + " ".repeat(Math.max(1, labelWidth() - Cells.width(label))) + three.get(j));
            }
        }
        return out;
    }

    /** 한 줄 평 호출에 넘길 탈락자 근황 한 줄: 첫 탈락자의 마지막 근황. */
    public static String rejectedNote(Selection s) {
        if (s.rejected().isEmpty()) return "";
        var who = s.rejected().getFirst().who();
        String text = s.story() != null ? s.story().rejected().getFirst().getLast() : fallbackElsewhere(s).getFirst();
        return who.code() + " " + who.name() + ": " + text;
    }

    /** 이야기가 없을 때의 근황. realNeed 에 맞는 사람은 다른 곳에서 성공한다. 성공 서사는 한 라운드에 1건까지. */
    static List<String> fallbackElsewhere(Selection s) {
        var tone = s.scenario().tone();
        var out = new ArrayList<String>();
        boolean successUsed = false;
        for (InterviewSession x : s.rejected()) {
            var who = x.who();
            String text;
            if (!successUsed && who.truth().matches(s.scenario().realNeed())) {
                var pool = EpilogueText.success(tone);
                text = pool.get(Math.floorMod(who.name().hashCode(), pool.size()));
                successUsed = true;
            } else if (who.truth().generated()) {
                text = EpilogueText.writtenElsewhere(who.truth().elsewhereNote(), who.role(), tone);
            } else {
                text = EpilogueText.elsewhere(who.truth().id(), tone);
            }
            if (who.hasQuirk("D4_KNOWS")) text += " " + EpilogueText.knowsTail();
            out.add(text);
        }
        return out;
    }

    /**
     * 채용자 관찰 기록: 사건 3줄(모델이 쓴 문장 또는 진실 × 톤의 표 문장)에, 면접에서 무너뜨렸거나 화나게 했거나 기괴 변주가 있으면 1줄을 더한다.
     * 날짜 순으로 정렬한다. 입사를 거절했으면 거절 기록만 남는다.
     */
    public static List<Line> hireEvents(Selection s) {
        var tone = s.scenario().tone();
        if (s.refused()) return EpilogueText.refused(tone);
        if (s.story() != null) {
            var labels = StoryData.hireLabels(tone);
            var out = new ArrayList<Line>();
            for (int k = 0; k < s.story().hire().size(); k++)
                out.add(new Line(labels.get(Math.min(k, labels.size() - 1)), s.story().hire().get(k)));
            return out;
        }
        var hired = s.hired();
        var truth = hired.who().truth();
        var lines = new ArrayList<>(truth.generated()
            ? EpilogueText.written(truth.hireNotes(), hired.who().role(), tone)
            : EpilogueText.hire(truth.id(), tone, s.scenario().interviewerIdentity()));
        if (hired.wasBroken()) lines.add(EpilogueText.broken(tone));
        else if (hired.everAngry() || hired.state() == AttitudeState.ANGRY) lines.add(EpilogueText.angry(tone));
        else if (hired.who().quirkOrNull() != null) lines.add(EpilogueText.quirk(hired.who().quirkOrNull().id(), tone));
        lines.sort(Comparator.comparingInt(l -> day(l.label())));
        return lines;
    }

    private static final Pattern WEEK = Pattern.compile("(\\d+)주차"), MONTH = Pattern.compile("(\\d+)개월"),
        DAY = Pattern.compile("D\\+(\\d+)");
    /** 영어판 시점: "Week 3", "Month 3". */
    private static final Pattern WEEK_EN = Pattern.compile("Week (\\d+)"), MONTH_EN = Pattern.compile("Month (\\d+)");

    /** "3주차", "3개월", "D+27"(영어판 "Week 3", "Month 3") 을 날짜 수로. 모르면 맨 앞. */
    static int day(String label) {
        Matcher m;
        if ((m = WEEK.matcher(label)).find()) return Integer.parseInt(m.group(1)) * 7;
        if ((m = MONTH.matcher(label)).find()) return Integer.parseInt(m.group(1)) * 30;
        if ((m = DAY.matcher(label)).find()) return Integer.parseInt(m.group(1));
        if ((m = WEEK_EN.matcher(label)).find()) return Integer.parseInt(m.group(1)) * 7;
        if ((m = MONTH_EN.matcher(label)).find()) return Integer.parseInt(m.group(1)) * 30;
        return 0;
    }

    /** 시점 칸의 폭. 영어판은 "Month 3"(7자) 뒤에도 두 칸이 남게 넓힌다. */
    static int labelWidth() { return Lang.pick(7, 9); }

    /** 사건 한 줄: 시점 칸을 맞춘다. */
    protected static String event(Line l) {
        String label = l.label();
        return "     " + label + " ".repeat(Math.max(1, labelWidth() - Cells.width(label))) + l.text();
    }

    /** "B 김민서 (31세)  숨은 적임자"(영어판 "B Emily Carter (31)  ..."). 보고서에서 처음으로 역할을 밝힌다. */
    protected static String hiredName(Selection s) {
        var who = s.hired().who();
        String age = Lang.en()
            ? (who.minor() ? who.age() + ", actually " + who.realAge() : String.valueOf(who.age()))
            : (who.minor() ? who.age() + "세, 실제 " + who.realAge() + "세" : who.age() + "세");
        return who.code() + " " + who.name() + " (" + age + ")  " + who.role().label();
    }

    protected static String rule() { return "─".repeat(RULE); }

    /** 등급 근거 한 줄(적합·안정). 플레이어가 무엇 때문에 이 등급인지 읽을 수 있게 한다. */
    protected static String basis(Selection s) {
        String line = String.format(Lang.t("적합 %d, 안정 %d = %.0f점", "Fit %d, stability %d = %.0f points"),
            s.match(), s.stability(), s.score());
        if (s.downgraded() && Grade.of(s.score()) != s.grade())
            line += Lang.t("  (놓친 적임자가 있어 한 단계 내림)", "  (down one grade: a better fit was passed over)");
        return line;
    }

    /** 적합 점수를 읽는 법. 이번 세 사람 중 가장 맞는 사람이 100이다. */
    private static final String MATCH_NOTE = "적합 100은 이번 지원자 중 이 자리에 가장 맞는 사람을 뽑았다는 뜻입니다.";

    protected static String matchNote() {
        return Lang.en() ? "Fit 100 means you hired the applicant best suited to this job." : MATCH_NOTE;
    }

    /** 보고서 한 줄 평이 비었으면 등급별 고정 문장. */
    protected static String comment(Selection s) {
        return s.comment().isBlank() ? EpilogueText.gradeComment(s.grade().name()) : s.comment();
    }
}
