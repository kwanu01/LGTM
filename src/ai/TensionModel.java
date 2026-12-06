package ai;

import core.GameConfig;
import core.InterviewSession;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import model.ClueMark;
import model.Probe;

/**
 * 발화 유형별 긴장·신뢰 변화, 단서, 태도 전이, 대사 지시를 계산한다 (문서 02 §7, §8-4).
 * 세션을 읽기만 하고, 결과(Outcome)는 세션이 자기 필드에 반영한다.
 */
public final class TensionModel {
    private TensionModel() {}

    /** directive 표의 열. PROBE 는 주장의 참·거짓으로 나뉜다. */
    enum Column { PROBE_LIE, PROBE_TRUE, PRESSURE, BLUFF, BAIT, IDLE }

    private static final Map<AttitudeState, Map<Column, Directive>> TABLE = new EnumMap<>(AttitudeState.class);

    static {
        row(AttitudeState.CALM, Directive.DODGE, Directive.REVEAL, Directive.NORMAL, Directive.NORMAL, Directive.NORMAL, Directive.NORMAL);
        row(AttitudeState.NERVOUS, Directive.DODGE, Directive.REVEAL, Directive.HESITATE, Directive.HESITATE, Directive.NORMAL, Directive.NORMAL);
        row(AttitudeState.PANIC, Directive.DODGE, Directive.REVEAL, Directive.FALTER, Directive.FALTER, Directive.HESITATE, Directive.HESITATE);
        row(AttitudeState.ANGRY, Directive.DODGE, Directive.REVEAL, Directive.COUNTER, Directive.COUNTER, Directive.HESITATE, Directive.NORMAL);
        row(AttitudeState.BROKEN, Directive.CONFESS, Directive.CONFESS, Directive.CONFESS, Directive.CONFESS, Directive.CONFESS, Directive.HESITATE);
    }

    private static void row(AttitudeState s, Directive... d) {
        var m = new EnumMap<Column, Directive>(Column.class);
        Column[] cols = Column.values();
        for (int i = 0; i < cols.length; i++) m.put(cols[i], d[i]);
        TABLE.put(s, m);
    }

    /** 한 턴의 계산 결과. */
    public record Outcome(MoveType move, AttitudeState state, Directive directive, int tension, int trust,
                          int angryTurns, List<ClueMark> newClues, Probe focus, boolean probeMiss,
                          boolean innocentPressure, boolean idle, boolean baitConfession, boolean newlyBroken,
                          boolean walkout) {}

    public static Outcome apply(MoveType move, String text, InterviewSession s, Random r) {
        return apply(move, QuestionKind.OTHER, text, s, r);
    }

    /**
     * kind 는 면접 기법으로 본 질문의 성격이다.
     * 위법 소지 질문은 판정 유형과 상관없이 지원자를 곤란하게 하고(신뢰 하락, 자존감이 높으면 화남), 단서를 남기지 않는다.
     * 꼬리질문은 주장 단어가 없어도 직전에 겨냥한 주장을 다시 찌른다. 사실인 주장은 첫 꼬리질문에 기꺼이 더 말한다.
     * 경험 질문은 아직 확인하지 않은 주장 하나를 겨냥한다(행동사건면접). 경험 질문과 꼬리질문은 잡담으로 세지 않는다.
     */
    public static Outcome apply(MoveType move, QuestionKind kind, String text, InterviewSession s, Random r) {
        var trait = s.who().trait();
        double resist = Math.max(0.1, trait.pressureResist());
        int turn = s.turnsUsed() + 1;
        double dt = 0;
        int dtr = 0;
        var clues = new ArrayList<ClueMark>();
        Probe focus = null;
        Column col;
        boolean miss = false, innocent = false, idle = false, bluffHit = false, baitConfess = false;
        boolean illegal = kind == QuestionKind.ILLEGAL;
        boolean method = kind == QuestionKind.BEHAVIORAL || kind == QuestionKind.FOLLOW_UP;
        Directive forced = null;

        if (illegal) {
            col = Column.IDLE;
            dt = GameConfig.ILLEGAL_TENSION;
            dtr = GameConfig.TRUST_ILLEGAL;
        } else switch (move) {
            case PROBE -> {
                focus = s.bestProbe(text, false);
                if (focus == null && kind == QuestionKind.FOLLOW_UP) focus = s.focus();
                // 경험 질문에는 지원자가 이력서 경험 하나를 골라 답한다. 사실이면 진가, 거짓이면 모순이 드러난다.
                if (focus == null && kind == QuestionKind.BEHAVIORAL) focus = s.nextUnchecked();
                if (focus == null) {
                    // 숫자나 의문사는 있어도 어느 주장도 찌르지 않은 질문. 경험·꼬리질문이면 긴장을 올리지 않는다.
                    miss = true;
                    col = Column.IDLE;
                    dt = method ? 0 : GameConfig.PROBE_MISS;
                } else if (focus.liar()) {
                    col = Column.PROBE_LIE;
                    dtr = GameConfig.TRUST_PROBE_LIE;
                    if (s.timesProbed(focus) == 0) {
                        dt = GameConfig.PROBE_LIE_FIRST / resist;
                        if (!s.revealed(focus)) clues.add(new ClueMark(ClueMark.Type.MISMATCH, focus.claim(), turn));
                    } else {
                        dt = GameConfig.PROBE_LIE_AGAIN / resist;
                        if (!s.pressureHit(focus)) clues.add(new ClueMark(ClueMark.Type.PRESSURE_HIT, focus.claim(), turn));
                    }
                } else {
                    col = Column.PROBE_TRUE;
                    if (s.timesProbed(focus) == 0) {
                        dt = GameConfig.PROBE_TRUE_FIRST;
                        dtr = GameConfig.TRUST_PROBE_TRUE_FIRST;
                        if (!s.revealed(focus)) clues.add(new ClueMark(ClueMark.Type.GEM, focus.claim(), turn));
                    } else if (kind == QuestionKind.FOLLOW_UP && s.timesProbed(focus) == 1) {
                        dt = GameConfig.FOLLOW_TRUE;
                        dtr = GameConfig.TRUST_FOLLOW_TRUE;
                    } else {
                        dt = GameConfig.PROBE_TRUE_AGAIN;
                        dtr = GameConfig.TRUST_PROBE_TRUE_AGAIN;
                    }
                }
            }
            case PRESSURE -> {
                col = Column.PRESSURE;
                if (s.mismatchCount() >= 1) {
                    dt = GameConfig.PRESSURE_WITH_EVIDENCE / resist;
                    dtr = GameConfig.TRUST_PRESSURE_WITH;
                } else {
                    dt = GameConfig.PRESSURE_WITHOUT / resist;
                    dtr = GameConfig.TRUST_PRESSURE_WITHOUT;
                    innocent = true;
                }
            }
            case BLUFF -> {
                col = Column.BLUFF;
                // 허세가 숨은 진실(거짓 주장)을 건드렸을 때만 적중. 진짜인 사람은 정면으로 반박한다.
                focus = s.bestProbe(text, true);
                if (focus != null) {
                    bluffHit = true;
                    dt = GameConfig.BLUFF_HIT / resist;
                    dtr = GameConfig.TRUST_BLUFF_HIT;
                    clues.add(new ClueMark(ClueMark.Type.BLUFF_HIT, focus.claim(), turn));
                } else {
                    dt = GameConfig.BLUFF_MISS;
                    dtr = GameConfig.TRUST_BLUFF_MISS;
                }
            }
            case BAIT -> {
                col = Column.BAIT;
                dt = GameConfig.BAIT;
                dtr = (int) Math.round(GameConfig.TRUST_BAIT * trait.warmth());
                if (s.who().truth().emotional() && !s.baitConfessed()) {
                    // 정서형 결함은 공감에 방어가 풀려 스스로 털어놓는다 (1회).
                    baitConfess = true;
                    forced = Directive.CONFESS;
                    focus = s.firstHidden();
                    if (focus != null) clues.add(new ClueMark(ClueMark.Type.MISMATCH, focus.claim(), turn));
                    clues.add(new ClueMark(ClueMark.Type.CONFESSION, "자진 고백", turn));
                }
            }
            default -> {
                col = Column.IDLE;
                dt = method ? 0 : GameConfig.IDLE;
                idle = !method;
            }
        }
        if (dt > 0) dt *= GameConfig.TENSION_SCALE;

        int tension = clamp((int) Math.round(s.tension() + dt));
        int trust = clamp(s.trust() + dtr);
        int mismatch = s.mismatchCount() + (int) clues.stream().filter(c -> c.type() == ClueMark.Type.MISMATCH).count();
        AttitudeState current = s.state();
        int angry = current == AttitudeState.ANGRY ? s.angryTurns() - 1 : s.angryTurns();
        AttitudeState next;
        boolean walkout = false, newlyBroken = false;

        boolean provoked = illegal || (move == MoveType.BLUFF && !bluffHit) || (move == MoveType.PRESSURE && innocent);
        if (current == AttitudeState.BROKEN) {
            next = AttitudeState.BROKEN;
        } else if (tension >= GameConfig.TENSION_PANIC_MAX || (mismatch >= 2 && move == MoveType.PRESSURE)) {
            next = AttitudeState.BROKEN;
            newlyBroken = true;
        } else if (provoked && trait.selfEsteem() >= GameConfig.ANGRY_SELF_ESTEEM
                   && trust < GameConfig.ANGRY_TRUST_BELOW && current != AttitudeState.ANGRY) {
            next = AttitudeState.ANGRY;
            angry = GameConfig.ANGRY_TURNS;
            tension = clamp(tension - 10);
        } else if (current == AttitudeState.ANGRY && angry > 0) {
            next = AttitudeState.ANGRY;
        } else {
            next = settle(current == AttitudeState.ANGRY ? level(s.tension()) : current, tension);
            angry = 0;
        }
        if (current == AttitudeState.ANGRY && move == MoveType.PRESSURE && next == AttitudeState.ANGRY
            && r.nextDouble() < GameConfig.WALKOUT_CHANCE)
            walkout = true;

        if (newlyBroken) {
            // 무너지는 순간 숨은 진실이 전부 깔린다. 정보는 최고, 대가는 등급에서 치른다.
            for (Probe p : s.who().truth().probes()) {
                boolean markedNow = clues.stream().anyMatch(c -> c.counts() && c.claim().equals(p.claim()));
                if (s.revealed(p) || markedNow) continue;
                clues.add(new ClueMark(p.liar() ? ClueMark.Type.MISMATCH : ClueMark.Type.GEM, p.claim(), turn));
            }
            clues.add(new ClueMark(ClueMark.Type.CONFESSION, "자백", turn));
            if (focus == null) focus = s.firstHidden();
        }

        if (illegal && !newlyBroken)
            forced = next == AttitudeState.ANGRY ? Directive.COUNTER : next == AttitudeState.BROKEN ? null : Directive.AWKWARD;
        Directive directive = forced != null ? forced : newlyBroken ? Directive.CONFESS : TABLE.get(next).get(col);
        return new Outcome(move, next, directive, tension, trust, Math.max(0, angry), List.copyOf(clues), focus,
            miss, innocent, idle, baitConfess, newlyBroken, walkout);
    }

    /** 긴장만으로 본 단계 (ANGRY·BROKEN 제외). */
    static AttitudeState level(int t) {
        if (t < GameConfig.TENSION_CALM_MAX) return AttitudeState.CALM;
        if (t < GameConfig.TENSION_NERVOUS_MAX) return AttitudeState.NERVOUS;
        return AttitudeState.PANIC;
    }

    /** 올라갈 때는 바로, 내려갈 때는 경계보다 HYSTERESIS 만큼 더 내려와야 풀린다. */
    static AttitudeState settle(AttitudeState current, int t) {
        int now = rank(current), target = rank(level(t));
        if (target >= now) return fromRank(target);
        int r = now;
        while (r > target && t < lower(r) - GameConfig.HYSTERESIS) r--;
        return fromRank(r);
    }

    private static int rank(AttitudeState s) {
        return switch (s) {
            case CALM -> 0;
            case NERVOUS -> 1;
            default -> 2;
        };
    }

    private static AttitudeState fromRank(int r) {
        return r == 0 ? AttitudeState.CALM : r == 1 ? AttitudeState.NERVOUS : AttitudeState.PANIC;
    }

    private static int lower(int rank) {
        return rank == 1 ? GameConfig.TENSION_CALM_MAX : GameConfig.TENSION_NERVOUS_MAX;
    }

    private static int clamp(int v) { return Math.max(0, Math.min(100, v)); }
}
