package core;

import ai.AttitudeState;
import ai.CannedLines;
import ai.Directive;
import ai.LlmClient;
import ai.MoveClassifier;
import ai.MoveType;
import ai.PromptBuilder;
import ai.QuestionKind;
import ai.Reply;
import ai.ReplyParser;
import ai.StubLlmClient;
import ai.TensionModel;
import java.util.ArrayList;
import data.InterviewKnowledge;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import model.ClueMark;
import model.Interviewee;
import model.Lang;
import model.Probe;
import model.Scenario;

/**
 * 지원자 한 명과의 대화 상태. 화면에 나가는 수치(남은 턴)와 판정에 쓰는 수치는 이 객체에서만 읽는다.
 * 렌더러는 계산하지 않는다.
 */
public final class InterviewSession {
    /** 지원자가 들어와 앉을 때 면접관이 건네는 말. 턴으로 세지 않는다. */
    public static String greeting() { return Lang.t("들어오세요. 앉으세요.", "Come in. Please, have a seat."); }

    /** 면접이 끝난 까닭. 퇴장 지문을 고른다. */
    public enum End { NONE, WALKOUT, TURNS, INTERVIEWER }

    private final Interviewee who;
    private final Scenario scenario;
    private final Random rng;
    private int turnsLeft = GameConfig.TURNS_PER_APPLICANT;
    private int turnsUsed;
    private int tension = GameConfig.START_TENSION;
    private int trust = GameConfig.START_TRUST;
    private AttitudeState state = AttitudeState.CALM;
    private final Map<Probe, Integer> probed = new HashMap<>();
    private final List<ClueMark> clues = new ArrayList<>();
    private String lastIntervieweeLine = "";
    /** 이 면접에서 지원자가 한 말. 되풀이를 거르는 데 쓴다. */
    private final List<String> spoken = new ArrayList<>();
    /** 이 면접의 대화(입장 인사부터). 프롬프트에는 최근 몇 마디만 들어간다. */
    private final List<PromptBuilder.Exchange> talk = new ArrayList<>();
    private int idleTurns, innocentPressure, angryTurns;
    private boolean wasBroken, everAngry, baitConfessed, tellShown, ended;
    private End end = End.NONE;
    private Probe focus;
    private Directive directive = Directive.NORMAL;
    /** 이번 턴(분류 중에는 직전 턴) 질문의 성격. */
    private QuestionKind kind = QuestionKind.OTHER;
    private InterviewKnowledge.Restricted restricted;
    private final Map<QuestionKind, Integer> asked = new EnumMap<>(QuestionKind.class);
    private final List<Ask> illegalAsks = new ArrayList<>();
    private int followUpsOnLies;

    /** 위법 소지 질문 한 건: 무엇을 물었는지와 면접관이 한 말. */
    public record Ask(String topic, String quote) {}

    public InterviewSession(Interviewee who, Scenario scenario, Random rng) {
        this.who = who;
        this.scenario = scenario;
        this.rng = rng;
    }

    /** 입장 인사. LLM 호출 1회, 턴은 쓰지 않는다. */
    public String greet(LlmClient llm) {
        directive = Directive.NORMAL;
        focus = null;
        kind = QuestionKind.OTHER;
        String line = speak(llm, greeting(), Directive.NORMAL);
        lastIntervieweeLine = line;
        spoken.add(line);
        talk.add(new PromptBuilder.Exchange(greeting(), line));
        return line;
    }

    /** 면접관 발화 한 줄을 처리한다. 판정은 전부 Java, LLM 호출은 정확히 1회. */
    public TurnResult take(String playerLine, LlmClient llm) {
        if (ended) throw new IllegalStateException("이미 끝난 면접입니다.");
        String text = MoveClassifier.normalize(playerLine);
        QuestionKind k = MoveClassifier.kind(text, this);
        MoveType move = MoveClassifier.classify(text, this);
        // 주장 단어가 없는 꼬리질문("그래서 본인은요?")도 직전에 겨냥한 주장을 다시 찌른다.
        if (k == QuestionKind.FOLLOW_UP && focus != null && move == MoveType.IDLE) move = MoveType.PROBE;
        // 경험 질문도 지원자가 고른 이력서 경험 하나를 확인하는 질문이 된다. "가장 힘들었던 경험"처럼 공감 어휘가 섞여도 같다.
        // 다만 사연을 숨긴 지원자는 아직 털어놓지 않았으면 공감(BAIT)으로 받아 털어놓는다.
        boolean opensUp = who.truth().emotional() && !baitConfessed;
        if (k == QuestionKind.BEHAVIORAL && nextUnchecked() != null
            && (move == MoveType.IDLE || (move == MoveType.BAIT && !opensUp))) move = MoveType.PROBE;
        var o = TensionModel.apply(move, k, text, this, rng);
        AttitudeState before = state;

        tension = o.tension();
        trust = o.trust();
        state = o.state();
        angryTurns = o.angryTurns();
        everAngry |= state == AttitudeState.ANGRY;
        wasBroken |= o.newlyBroken();
        baitConfessed |= o.baitConfession();
        if (o.innocentPressure()) innocentPressure++;
        if (o.idle()) idleTurns++;
        if (move == MoveType.PROBE && o.focus() != null) probed.merge(o.focus(), 1, Integer::sum);
        clues.addAll(o.newClues());
        focus = o.focus();
        directive = o.directive();
        kind = k;
        asked.merge(k, 1, Integer::sum);
        restricted = k == QuestionKind.ILLEGAL ? InterviewKnowledge.restricted(text).orElse(null) : null;
        if (restricted != null) illegalAsks.add(new Ask(restricted.label(), ReplyParser.sanitizePlayer(playerLine)));
        if (k == QuestionKind.FOLLOW_UP && focus != null && focus.liar()) followUpsOnLies++;
        turnsUsed++;
        turnsLeft--;

        String asked = ReplyParser.sanitizePlayer(playerLine);
        String line = speak(llm, asked, directive);
        lastIntervieweeLine = line;
        spoken.add(line);
        talk.add(new PromptBuilder.Exchange(asked, line));

        if (o.walkout()) {
            ended = true;
            end = End.WALKOUT;
        } else if (turnsLeft <= 0) {
            ended = true;
            end = End.TURNS;
        }
        // 몸짓은 숨긴 것을 건드린 턴에만 한 번 보인다: 피하거나 털어놓거나, 이번 턴에 무언가 드러났을 때.
        String tell = null;
        if (!tellShown && !ended && touched(directive, o.newClues())) {
            tellShown = true;
            tell = who.truth().tell();
        }
        return new TurnResult(move, line, before, state, o.newClues(), directive, tell, ended, endReason());
    }

    static boolean touched(Directive d, List<ClueMark> newClues) {
        return d == Directive.DODGE || d == Directive.CONFESS || !newClues.isEmpty();
    }

    private String speak(LlmClient llm, String playerLine, Directive d) {
        Optional<Reply> reply = llm.say(this, playerLine, d);
        if (reply.isPresent() && reply.get().claimedState() != null && reply.get().claimedState() != state)
            GameLog.write("state-mismatch " + who.code() + " java=" + state + " model=" + reply.get().claimedState());
        // 모델이 실패한 턴은 기본 대사 모드의 지시별 대사로 잇는다. 상태별 고정 문장 하나만 쓰면 실패가 이어질 때 같은 말을 되풀이한다.
        Optional<String> said = reply.map(Reply::line).filter(s -> !s.isBlank());
        // 앞서 한 말을 그대로 다시 읽은 문장은 뺀다. 다 빠지면 "앞에서 말씀드린 그대로"라는 짧은 대사로 잇는다.
        if (said.isPresent() && ReplyParser.dropRepeats(said.get(), spoken) == null)
            return StubLlmClient.again(d, turnsUsed, lastIntervieweeLine);
        return said.map(s -> ReplyParser.dropRepeats(s, spoken))
            .or(() -> FALLBACK.say(this, playerLine, d).map(Reply::line).filter(s -> !s.isBlank() && !s.equals(lastIntervieweeLine)))
            .orElse(CannedLines.line(state));
    }

    private static final StubLlmClient FALLBACK = new StubLlmClient();

    /** 면접관이 대화로 끝냈을 때. */
    public void endByInterviewer() {
        ended = true;
        end = End.INTERVIEWER;
    }

    // ---- 판정에 쓰는 읽기 전용 질의 ----

    /**
     * 문장이 가장 많이 건드린 주장. liarOnly 면 거짓 주장만 본다. 없으면 null.
     * 이력서 줄을 번호로 가리키면("첫 줄 얘기 좀 해 주세요") 그 줄의 주장이 먼저다.
     */
    public Probe bestProbe(String text, boolean liarOnly) {
        Probe line = lineProbe(MoveClassifier.resumeLine(text));
        if (line != null && (!liarOnly || line.liar())) return line;
        Probe best = null;
        int most = 0;
        for (Probe p : who.truth().probes()) {
            if (liarOnly && !p.liar()) continue;
            int h = p.hits(text);
            if (h > most) {
                most = h;
                best = p;
            }
        }
        return best;
    }

    /**
     * 이력서 n번째 줄(1–3)에 적힌 주장. 주장 문장이 그 줄에 들어 있으면 그 주장이고, 아니면 그 줄에 질문 단어가 가장 많이 든 주장이다.
     * 어느 주장도 그 줄과 닿지 않거나 n 이 0 이면 null.
     */
    public Probe lineProbe(int n) {
        if (n < 1 || n > 3) return null;
        String text = who.resume().lines().get(n - 1).toLowerCase();
        Probe best = null;
        int most = 0;
        for (Probe p : who.truth().probes()) {
            int score = p.hits(text) + (text.contains(p.claim().toLowerCase()) ? 10 : 0);
            if (score > most) {
                most = score;
                best = p;
            }
        }
        return best;
    }

    public int timesProbed(Probe p) { return probed.getOrDefault(p, 0); }

    /** 이 주장의 모순 또는 진가가 이미 드러났는가. */
    public boolean revealed(Probe p) {
        return clues.stream().anyMatch(c -> c.counts() && c.claim().equals(p.claim()));
    }

    public boolean pressureHit(Probe p) {
        return clues.stream().anyMatch(c -> c.type() == ClueMark.Type.PRESSURE_HIT && c.claim().equals(p.claim()));
    }

    /** 아직 드러나지 않은 첫 거짓 주장. 없으면 아직 드러나지 않은 첫 주장. */
    public Probe firstHidden() {
        for (Probe p : who.truth().probes()) if (p.liar() && !revealed(p)) return p;
        for (Probe p : who.truth().probes()) if (!revealed(p)) return p;
        return null;
    }

    /** 면접관이 한 번이라도 물었거나(허세 포함) 진위가 드러난 주장 수. */
    public int checkedClaims() {
        return (int) who.truth().probes().stream()
            .filter(p -> timesProbed(p) > 0 || clues.stream().anyMatch(c -> c.claim().equals(p.claim())))
            .count();
    }

    /** 확인하지 않은 주장. */
    public List<Probe> uncheckedClaims() {
        return who.truth().probes().stream()
            .filter(p -> timesProbed(p) == 0 && clues.stream().noneMatch(c -> c.claim().equals(p.claim())))
            .toList();
    }

    /** 경험 질문에 지원자가 꺼낼 경험: 아직 확인하지 않은 첫 주장. 없으면 null. */
    public Probe nextUnchecked() {
        var left = uncheckedClaims();
        return left.isEmpty() ? null : left.getFirst();
    }

    public int asked(QuestionKind k) { return asked.getOrDefault(k, 0); }

    public int mismatchCount() { return count(ClueMark.Type.MISMATCH); }
    public int gemCount() { return count(ClueMark.Type.GEM); }

    private int count(ClueMark.Type type) {
        return (int) clues.stream().filter(c -> c.type() == type).count();
    }


    public Interviewee who() { return who; }
    public Scenario scenario() { return scenario; }
    public int turnsLeft() { return turnsLeft; }
    public int turnsUsed() { return turnsUsed; }
    public int tension() { return tension; }
    public int trust() { return trust; }
    public AttitudeState state() { return state; }
    public int angryTurns() { return angryTurns; }
    public List<ClueMark> clues() { return Collections.unmodifiableList(clues); }
    public String lastIntervieweeLine() { return lastIntervieweeLine; }
    /** 프롬프트에 넣을 최근 대화(오래된 것부터, 최대 RECENT_EXCHANGES 마디). */
    public List<PromptBuilder.Exchange> recent() {
        return List.copyOf(talk.subList(Math.max(0, talk.size() - GameConfig.RECENT_EXCHANGES), talk.size()));
    }
    public int idleTurns() { return idleTurns; }
    public int innocentPressure() { return innocentPressure; }
    public boolean wasBroken() { return wasBroken; }
    public boolean everAngry() { return everAngry; }
    public boolean baitConfessed() { return baitConfessed; }
    public boolean ended() { return ended; }
    public End end() { return end; }

    /** 끝난 까닭을 한 문장으로. 끝나지 않았으면 "". */
    public String endReason() {
        return switch (end) {
            case NONE -> "";
            case WALKOUT -> Lang.t("지원자가 먼저 자리에서 일어났다.", "The applicant stands up first.");
            case TURNS -> Lang.t("면접 종료", "Interview over");
            case INTERVIEWER -> Lang.t("면접관이 면접을 마쳤다.", "The interviewer ends the interview.");
        };
    }
    /** 이번 턴 대사가 겨냥한 주장. 프롬프트의 초점 줄에 쓰인다. */
    public Probe focus() { return focus; }
    public Directive directive() { return directive; }
    public QuestionKind kind() { return kind; }
    /** 이번 턴이 위법 소지 질문이면 그 정보 종류, 아니면 null. */
    public InterviewKnowledge.Restricted restricted() { return restricted; }
    public List<Ask> illegalAsks() { return Collections.unmodifiableList(illegalAsks); }
    /** 거짓 주장을 겨냥한 꼬리질문 수. */
    public int followUpsOnLies() { return followUpsOnLies; }
}
