package core;

import ai.LlmClient;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.AtomicReferenceArray;
import model.Interviewee;
import model.IntervieweeFactory;
import model.Scenario;
import model.ScenarioPool;
import ui.Loading;

/**
 * 다음 면접의 배경과 지원자 3인을 미리 준비한다.
 * 표에서 3인을 먼저 조합해 뼈대(역할·진위·성격)로 쓰고, 뒤에서 모델이 한 명씩 내용을 새로 쓴다.
 * 두 번 다 실패한 자리와 기다리는 시간 안에 못 끝낸 자리는 표의 지원자가 그대로 나간다.
 */
final class Casting {
    private final int number;
    private final Scenario scenario;
    private final List<Interviewee> table;
    /** 직전 면접의 3인. 이름·경력·자기소개가 되풀이되지 않게 함께 넘긴다. */
    private final List<Interviewee> previous;
    private final AtomicReferenceArray<Interviewee> made;
    /** 자리마다 쓰기 시작한 시각과 끝난 시각(성공이든 두 번 실패든). 아직이면 0. 대기 화면의 진행 막대가 읽는다. */
    private final AtomicLongArray startMs, endMs;
    private final long beganMs = System.currentTimeMillis();
    private final Thread worker;
    private volatile boolean closed;
    private volatile long closedMs;

    /** rng 는 이 자리(게임 스레드)에서만 쓴다. 뒤에서 도는 생성은 rng 를 건드리지 않는다. */
    static Casting start(int number, ScenarioPool pool, IntervieweeFactory factory, Random r, LlmClient llm,
                         boolean generate, List<Interviewee> previous) {
        Scenario s = pool.pick(number, r);
        // 로컬 LLM 이 없으면 미리 써 둔 지원자 3인이 그대로 앉는다. 다시 쓰지 않으므로 기다릴 것도 없다.
        var packed = generate && llm != null ? llm.lineup(s, r) : java.util.Optional.<List<Interviewee>>empty();
        if (packed.isPresent()) return new Casting(number, s, packed.get(), List.copyOf(previous), null);
        return new Casting(number, s, factory.compose(s, number, r, generate && llm != null && llm.writes()), List.copyOf(previous), generate ? llm : null);
    }

    private Casting(int number, Scenario scenario, List<Interviewee> table, List<Interviewee> previous, LlmClient llm) {
        this.number = number;
        this.scenario = scenario;
        this.table = table;
        this.previous = previous;
        this.made = new AtomicReferenceArray<>(table.size());
        this.startMs = new AtomicLongArray(table.size());
        this.endMs = new AtomicLongArray(table.size());
        this.worker = llm == null ? null
            : Thread.ofPlatform().daemon().name("lgtm-casting-" + number).start(() -> write(llm));
    }

    private void write(LlmClient llm) {
        for (int i = 0; i < table.size() && !closed; i++) {
            startMs.set(i, System.currentTimeMillis());
            for (int attempt = 0; attempt < GameConfig.APPLICANT_ATTEMPTS && !closed; attempt++) {
                var who = llm.applicant(scenario, table.get(i), others(i));
                if (who.isPresent()) {
                    if (!closed) made.set(i, who.get());
                    break;
                }
            }
            if (!closed) endMs.set(i, System.currentTimeMillis());
        }
    }

    /**
     * i 번 자리를 뺀 나머지 자리에 지금 앉을 사람(모델이 쓴 사람이 있으면 그 사람, 없으면 표의 사람)과 직전 면접의 3인.
     * 새 이름은 이들과 겹치면 안 된다. 그래야 어느 자리가 표로 돌아가도 이름이 겹치지 않는다.
     */
    private List<Interviewee> others(int i) {
        var out = new ArrayList<Interviewee>();
        for (int k = 0; k < table.size(); k++) if (k != i) out.add(at(k));
        out.addAll(previous);
        return out;
    }

    /** 모델이 쓴 사람, 없으면 표의 사람. 표의 사람에게는 모델이 쓸 때만 붙이는 60–70대 나이를 붙이지 않는다. */
    private Interviewee at(int k) {
        var m = made.get(k);
        return m != null ? m : table.get(k).asTable();
    }

    boolean ready() { return worker == null || !worker.isAlive(); }

    /** 생성이 끝나기를 최대 ms 기다린다. 끝났으면 true. */
    boolean await(long ms) {
        if (worker == null) return true;
        try {
            worker.join(Math.max(1, ms));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return ready();
    }

    /**
     * 지금까지의 진행 상태. guessMs 는 이 판에 받은 사람이 아직 없을 때 쓰는 한 사람 시간이다.
     * 3인을 확정한 뒤에는 못 끝낸 자리도 표의 지원자로 채웠으므로 받은 것으로 친다.
     */
    Loading loading(long guessMs) {
        int n = table.size();
        long now = System.currentTimeMillis();
        long[] start = new long[n], end = new long[n];
        for (int i = 0; i < n; i++) {
            start[i] = startMs.get(i);
            end[i] = endMs.get(i);
            if (closed && end[i] == 0) {
                end[i] = closedMs;
                if (start[i] == 0) start[i] = closedMs;
            }
        }
        return Loading.of(codes(), start, end, beganMs, closed ? closedMs : now, guessMs);
    }

    /** 이 판에서 끝까지 쓴 자리의 평균 시간. 다음 판 진행 막대의 첫 어림값으로 쓴다. */
    OptionalLong averageMs() {
        long sum = 0;
        int done = 0;
        for (int i = 0; i < table.size(); i++) {
            if (endMs.get(i) > 0) {
                sum += endMs.get(i) - startMs.get(i);
                done++;
            }
        }
        return done == 0 ? OptionalLong.empty() : OptionalLong.of(sum / done);
    }

    /** 생성이 끝나기를 최대 maxMs 기다린 뒤 3인을 확정한다. 그 뒤에 끝난 생성은 버린다. */
    List<Interviewee> lineup(long maxMs) {
        if (worker != null) {
            try {
                worker.join(maxMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            closedMs = System.currentTimeMillis();
            closed = true;
            if (worker.isAlive()) worker.interrupt();
        }
        var out = new ArrayList<Interviewee>();
        var log = new StringBuilder("casting round=" + number + " " + scenario.id());
        for (int k = 0; k < table.size(); k++) {
            var who = at(k);
            out.add(who);
            log.append(' ').append(who.code()).append('=').append(who.truth().generated() ? "model" : "table")
                .append(':').append(who.age()).append(who.minor() ? "/" + who.realAge() : "");
        }
        GameLog.write(log.toString());
        return List.copyOf(out);
    }

    /** 이 준비를 버린다(타이틀에서 언어를 바꿨을 때). 뒤에서 쓰던 지원자는 쓰지 않는다. */
    void cancel() {
        closedMs = System.currentTimeMillis();
        closed = true;
        if (worker != null && worker.isAlive()) worker.interrupt();
    }

    int number() { return number; }
    Scenario scenario() { return scenario; }
    int size() { return table.size(); }

    /** 입장 순서 번호(A, B, C). */
    List<String> codes() { return table.stream().map(Interviewee::code).toList(); }
}
