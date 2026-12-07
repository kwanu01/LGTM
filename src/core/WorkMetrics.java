package core;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import model.Lang;
import model.Tone;

/**
 * 채용자의 90일 근무 지표. Java가 역할·진실·면접 기록으로 정하고, 90일 이야기 프롬프트와 보고서 표가 같은 값을 쓴다.
 * 네 칸의 뜻은 배경에 따라 다르게 읽는다: 일상 배경은 지각·실수·칭찬·불만, 기밀 배경은 보고 누락·보안 위반·임무 완수·내부 경고.
 * 같은 채용은 늘 같은 값이다(이름·배경·판 번호로 정함).
 */
public record WorkMetrics(int late, int mistakes, int praise, int complaints) {
    /** 보통 신입의 90일. 보고서 표에서 비교 줄로 쓴다. */
    public static final WorkMetrics USUAL = new WorkMetrics(1, 2, 1, 1);

    public WorkMetrics {
        late = Math.max(0, late);
        mistakes = Math.max(0, mistakes);
        praise = Math.max(0, praise);
        complaints = Math.max(0, complaints);
    }

    public static List<String> labels(Tone tone) {
        if (Lang.en())
            return tone == Tone.SECRET ? List.of("Missed reports", "Breaches", "Missions done", "Warnings")
                                       : List.of("Late", "Mistakes", "Praise", "Complaints");
        return tone == Tone.SECRET ? List.of("보고 누락", "보안 위반", "임무 완수", "내부 경고")
                                   : List.of("지각", "실수", "칭찬", "불만");
    }

    /** 값 뒤에 붙는 단위. 영어판은 숫자만 쓴다. */
    public static List<String> units(Tone tone) {
        return Lang.en() ? List.of("", "", "", "") : List.of("회", "건", "건", "건");
    }

    public List<Integer> values() { return List.of(late, mistakes, praise, complaints); }

    /** "지각 2회, 실수 5건, 칭찬 0건, 불만 3건"(영어판 "late arrivals 2, mistakes 5, praise 0, complaints 3"). 이야기 프롬프트에 넣는다. */
    public String text(Tone tone) {
        var labels = Lang.en() ? promptLabelsEn(tone) : labels(tone);
        var units = units(tone);
        var values = values();
        var parts = new java.util.ArrayList<String>();
        for (int k = 0; k < labels.size(); k++) parts.add(labels.get(k) + " " + values.get(k) + units.get(k));
        return String.join(", ", parts);
    }

    /** 영어 프롬프트에 넣는 이름. 표의 짧은 이름보다 뜻을 분명히 쓴다. */
    private static List<String> promptLabelsEn(Tone tone) {
        return tone == Tone.SECRET ? List.of("missed reports", "security breaches", "missions completed", "internal warnings")
                                   : List.of("late arrivals", "mistakes", "praise", "complaints");
    }

    /**
     * 부풀린 이력은 실수·불만이 많고, 면접에서 거짓을 밝혀냈으면 미리 대비해 조금 줄어든다.
     * 숨은 적임자는 칭찬이 많고(이 자리에 맞으면 더), 절박한 무난한 지원자는 지각·결근이 잦다(면접에서 사정을 털어놓았으면 덜하다).
     * 면접에서 무너뜨렸거나 화나게 한 채용자는 불만이 하나 는다. 일터 사건(IncidentData)도 센다.
     */
    public static WorkMetrics of(Selection sel) {
        var h = sel.hired();
        var who = h.who();
        var t = who.truth();
        var r = new Random(Objects.hash(who.name(), sel.scenario().id(), sel.round().number()));
        boolean fit = t.matches(sel.scenario().realNeed());
        int late, mistakes, praise, complaints;
        switch (who.role()) {
            case TRAP -> {
                boolean exposed = h.mismatchCount() > 0;
                late = r.nextInt(3);
                mistakes = 4 + r.nextInt(4) - (exposed ? 2 : 0);
                praise = r.nextInt(2);
                complaints = 2 + r.nextInt(3) - (exposed ? 1 : 0);
            }
            case GEM -> {
                late = r.nextInt(2);
                mistakes = fit ? r.nextInt(2) : 1 + r.nextInt(2);
                praise = (fit ? 3 : 1) + r.nextInt(3);
                complaints = fit ? 0 : r.nextInt(2);
            }
            default -> {
                if (t.emotional()) {
                    late = (h.baitConfessed() ? 1 : 3) + r.nextInt(3);
                    mistakes = 1 + r.nextInt(3);
                    praise = r.nextInt(2);
                    complaints = r.nextInt(2);
                } else {
                    late = r.nextInt(2);
                    mistakes = 1 + r.nextInt(2);
                    praise = (fit ? 2 : 1) + r.nextInt(2);
                    complaints = r.nextInt(2);
                }
            }
        }
        if (h.wasBroken() || h.everAngry()) complaints++;
        // 일터 사건: 부풀린 이력이 일으킨 일은 실수·불만, 숨은 적임자가 막아 낸 일은 칭찬, 무난한 지원자의 작은 실수는 실수 하나.
        var inc = sel.incident();
        if (inc != null) switch (inc.role()) {
            case TRAP -> { mistakes++; complaints++; }
            case GEM -> praise++;
            case BASE -> mistakes++;
        }
        return new WorkMetrics(late, mistakes, praise, complaints);
    }
}
