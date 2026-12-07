package core;

import model.Lang;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Random;
import model.Interviewee;
import model.IntervieweeFactory;
import model.Scenario;
import model.ScenarioPool;

/** 한 라운드: 배경 배정, 지원자 3인, 선발. */
public final class Round {
    private static final Map<String, String> DOC_PREFIX = Map.of(
        "OBSERVE_3", "3-구역", "ERASE_TEAM", "소거", "CONTAIN", "격리", "FRONT_CO", "대외", "DATA_PURGE", "정제");
    private static final Map<String, String> DOC_PREFIX_EN = Map.of(
        "OBSERVE_3", "Z3", "ERASE_TEAM", "ERASE", "CONTAIN", "CONTAIN", "FRONT_CO", "FRONT", "DATA_PURGE", "PURGE");

    private final int number;
    private final Scenario scenario;
    private final List<InterviewSession> sessions;
    private final int clearance;

    private Round(int number, Scenario scenario, List<InterviewSession> sessions, int clearance) {
        this.number = number;
        this.scenario = scenario;
        this.sessions = sessions;
        this.clearance = clearance;
    }

    /** 표에서 바로 3인을 조합한다 (검사용). 게임은 Casting 으로 미리 준비한 3인을 of() 로 넘긴다. */
    public static Round create(int number, ScenarioPool pool, IntervieweeFactory factory, Random r) {
        Scenario s = pool.pick(number, r);
        return of(number, s, factory.compose(s, number, r), r);
    }

    public static Round of(int number, Scenario s, List<Interviewee> people, Random r) {
        var sessions = people.stream().map(p -> new InterviewSession(p, s, r)).toList();
        return new Round(number, s, sessions, 1 + r.nextInt(3));
    }

    /** 기밀 보고서 문서번호. */
    public String documentNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MMdd"));
        if (Lang.en())
            return DOC_PREFIX_EN.getOrDefault(scenario.id(), "HQ") + "-" + date + "-AUDIT-" + String.format("%02d", number);
        String prefix = DOC_PREFIX.getOrDefault(scenario.id(), "본부");
        return prefix + "-" + date + "-감사-" + String.format("%02d", number);
    }

    public int number() { return number; }
    public Scenario scenario() { return scenario; }
    public List<InterviewSession> sessions() { return sessions; }
    public int clearance() { return clearance; }
}
