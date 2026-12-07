package core;

import model.Lang;
import ai.AttitudeState;
import data.IncidentData;
import java.util.List;
import model.HiddenTruth;
import model.Incident;
import model.Role;
import model.Scenario;
import model.Story;
import model.TruthKind;

/**
 * 최종 선택과 등급 계산 (문서 01 §8-2).
 * score = 0.65 × 적합 + 0.35 × 안정, 탈락자 중 더 맞는 사람이 있었으면 1단계 하락.
 * 적합은 그 판에서 고를 수 있었던 가장 맞는 사람을 100으로 놓은 비율이다. 숨은 적임자가 없는 판도 있기 때문이다.
 * 안정은 채용자를 무너뜨렸거나 화나게 했는지, 겉도는 질문 수, 채용 뒤 법 문제(미성년자 채용, 법 문제로 번진 일터 사건)로 깎인다.
 * 문서 01의 통찰(숨긴 사정을 끌어낸 비율)은 쓰지 않는다.
 */
public final class Selection {
    private final Round round;
    private final InterviewSession hired;
    private final boolean refused;
    private final int match, stability;
    private final double score;
    private final Grade grade;
    private final boolean downgraded;
    /** 채용자가 90일 안에 겪은 일터 사건. 없거나 입사를 거절했으면 null. */
    private final Incident incident;
    private String comment = "";
    /** 모델이 쓴 90일 이야기. 없으면 보고서는 미리 쓴 문장을 쓴다. */
    private Story story;
    private WorkMetrics metrics;

    private Selection(Round round, InterviewSession hired, boolean refused, int match, int stability,
                      double score, Grade grade, boolean downgraded, Incident incident) {
        this.round = round;
        this.hired = hired;
        this.refused = refused;
        this.match = match;
        this.stability = stability;
        this.score = score;
        this.grade = grade;
        this.downgraded = downgraded;
        this.incident = incident;
    }

    public static Selection of(Round round, int hiredIndex) {
        var hired = round.sessions().get(hiredIndex);
        var scenario = round.scenario();
        // 무너뜨린 숨은 적임자는 채용을 거절한다.
        boolean refused = hired.wasBroken() && hired.who().role() == Role.GEM;
        int raw = refused ? 0 : matchScore(hired.who().truth(), scenario);
        int best = round.sessions().stream().mapToInt(s -> matchScore(s.who().truth(), scenario)).max().orElse(raw);
        int match = best <= 0 ? raw : clamp((int) Math.round(100.0 * raw / best));

        int totalIdle = round.sessions().stream().mapToInt(InterviewSession::idleTurns).sum();
        // 미리 써 둔 지원자의 90일 이야기는 판 번호 0으로 정한 일터 사건을 넣어 썼다. 등급도 같은 사건을 본다.
        int key = hired.who().truth().packed() ? 0 : round.number();
        Incident incident = refused ? null : IncidentData.pick(hired.who(), scenario, key).orElse(null);
        boolean legal = !legalReasons(hired, refused, incident).isEmpty();
        int stability = clamp(100
            - (hired.wasBroken() ? GameConfig.BROKEN_HIRE_PENALTY : 0)
            - (hired.state() == AttitudeState.ANGRY ? GameConfig.ANGRY_HIRE_PENALTY : 0)
            - (legal ? GameConfig.LEGAL_PENALTY : 0)
            - GameConfig.IDLE_PENALTY * totalIdle);
        double score = GameConfig.W_MATCH * match + GameConfig.W_STABILITY * stability;
        Grade grade = Grade.of(score);
        boolean missedBetter = round.sessions().stream()
            .filter(s -> s != hired)
            .anyMatch(s -> s.who().truth().matches(scenario.realNeed())
                && matchScore(s.who().truth(), scenario) > raw);
        if (missedBetter) grade = grade.lower();
        return new Selection(round, hired, refused, match, stability, score, grade, missedBetter, incident);
    }

    /** 채용 뒤 법 문제가 된 일: 나이를 속인 미성년자 채용, 법 문제로 번진 일터 사건. 안정 점수는 하나든 둘이든 한 번 깎는다. */
    private static List<String> legalReasons(InterviewSession hired, boolean refused, Incident incident) {
        if (refused) return List.of();
        var out = new java.util.ArrayList<String>();
        if (hired.who().minor()) out.add(Lang.t("나이를 속인 미성년자 채용", "Hired a minor who lied about their age"));
        if (incident != null && incident.legal()) out.add(incident.label());
        return List.copyOf(out);
    }

    public List<String> legalReasons() { return legalReasons(hired, refused, incident); }

    public Incident incident() { return incident; }

    /** 채용자 진실과 realNeed 의 부분 일치 가중. */
    public static int matchScore(HiddenTruth truth, Scenario s) {
        boolean fit = truth.matches(s.realNeed());
        if (truth.kind() == TruthKind.GEM) return fit ? GameConfig.MATCH_GEM : GameConfig.MATCH_GEM_OFF;
        if (truth.kind() == TruthKind.NEUTRAL) return fit ? GameConfig.MATCH_NEUTRAL_FIT : GameConfig.MATCH_NEUTRAL;
        return GameConfig.MATCH_DEFECT;
    }

    /** 보고서 렌더 검사와 시연용: 같은 선택에 등급만 바꾼 사본. */
    public Selection withGrade(Grade g) {
        var copy = new Selection(round, hired, refused, match, stability, score, g, downgraded, incident);
        copy.comment = comment;
        copy.story = story;
        copy.metrics = metrics;
        return copy;
    }

    public List<InterviewSession> rejected() {
        return round.sessions().stream().filter(s -> s != hired).toList();
    }

    /** LLM 한 줄 평에 넘길 사실 3개. 누구의 일인지 붙여야 모델이 탈락자 근황을 채용자 일로 섞지 않는다. */
    public List<String> facts(List<String> hireLines, String rejectedNote) {
        String name = hired.who().name();
        if (Lang.en())
            return List.of("Hired: " + name + (refused ? " (declined the offer)" : ""),
                "Hired " + name + ": " + (hireLines.isEmpty() ? "nothing notable" : hireLines.get(Math.min(1, hireLines.size() - 1))),
                rejectedNote.isBlank() ? "Rejected applicants: no news" : "Rejected applicant " + rejectedNote);
        String who = "채용자 " + name + (refused ? " (입사 거절)" : "");
        String event = "채용자 " + name + ": "
            + (hireLines.isEmpty() ? "특이사항 없음" : hireLines.get(Math.min(1, hireLines.size() - 1)));
        String other = rejectedNote.isBlank() ? "탈락자 근황 없음" : "탈락자 " + rejectedNote;
        return List.of(who, event, other);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(100, v)); }

    public Round round() { return round; }
    public InterviewSession hired() { return hired; }
    public boolean refused() { return refused; }
    public int match() { return match; }
    public int stability() { return stability; }
    public double score() { return score; }
    public Grade grade() { return grade; }
    public boolean downgraded() { return downgraded; }
    public String comment() { return comment; }
    public void comment(String text) { comment = text == null ? "" : text; }
    public Scenario scenario() { return round.scenario(); }
    public Story story() { return story; }
    public void story(Story s) { story = s; }

    /** 채용자의 90일 근무 지표. 입사를 거절했으면 null. */
    public WorkMetrics metrics() {
        if (refused) return null;
        if (metrics == null) metrics = WorkMetrics.of(this);
        return metrics;
    }
}
