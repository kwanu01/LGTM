package ai;

import core.GameConfig;
import core.InterviewSession;
import data.InterviewKnowledge;
import data.MoveWords;
import java.util.List;
import model.Lang;
import model.Probe;

/**
 * 면접관 발화를 5유형으로 나눈다. LLM이 아니라 어휘 규칙과 상태 규칙이다 (문서 03 §3-4).
 * 우선순위 BLUFF > PRESSURE > PROBE > BAIT > IDLE.
 */
public final class MoveClassifier {
    private MoveClassifier() {}

    public static MoveType classify(String raw, InterviewSession s) {
        String t = normalize(raw);
        if (containsAny(t, MoveWords.BLUFF)) return MoveType.BLUFF;
        if (containsAny(t, MoveWords.PRESSURE)) return MoveType.PRESSURE;
        if (containsAny(t, MoveWords.BAIT_FIRST)) return MoveType.BAIT;
        if (looksLikeProbe(t, s)) return MoveType.PROBE;
        if (containsAny(t, MoveWords.BAIT)) return MoveType.BAIT;
        return MoveType.IDLE;
    }

    /**
     * 질문의 성격. 위법 소지 질문 → 꼬리질문 → 경험 질문 순서로 본다.
     * 꼬리질문은 직전 턴이 주장 하나를 겨냥했거나 경험 질문이었고, 이번 문장에 꼬리질문 표지가 있으며,
     * 다른 주장을 새로 찌르지 않을 때다. 표지 없이 같은 주장을 또 물으면 되풀이(꼬리질문 아님)다.
     * "대답부터 하세요"처럼 앞 질문에 답하라는 지적도 꼬리질문이다. 겉도는 질문으로 세지 않는다.
     */
    public static QuestionKind kind(String raw, InterviewSession s) {
        String t = normalize(raw);
        if (InterviewKnowledge.restricted(t).isPresent()) return QuestionKind.ILLEGAL;
        if (s != null && s.turnsUsed() > 0 && InterviewKnowledge.correction(t)) return QuestionKind.FOLLOW_UP;
        if (s != null && s.turnsUsed() > 0 && containsAny(t, InterviewKnowledge.FOLLOW_UP)) {
            Probe prev = s.focus();
            Probe now = s.bestProbe(t, false);
            if (prev != null && (now == null || now == prev)) return QuestionKind.FOLLOW_UP;
            if (prev == null && now == null && (s.kind() == QuestionKind.BEHAVIORAL || s.kind() == QuestionKind.FOLLOW_UP))
                return QuestionKind.FOLLOW_UP;
        }
        if (containsAny(t, InterviewKnowledge.BEHAVIORAL) || InterviewKnowledge.PAST.matcher(t).find())
            return QuestionKind.BEHAVIORAL;
        return QuestionKind.OTHER;
    }

    /** 사실 단위 질문: 숫자, 의문사, 이 지원자 주장의 trigger 단어, 또는 이력서 줄을 번호로 가리킴. */
    static boolean looksLikeProbe(String t, InterviewSession s) {
        if (t.chars().anyMatch(Character::isDigit)) return true;
        if (containsAny(t, MoveWords.PROBE)) return true;
        return s != null && (s.who().truth().probes().stream().anyMatch(p -> p.hits(t) > 0) || s.lineProbe(resumeLine(t)) != null);
    }

    /** 문장이 번호로 가리키는 이력서 줄(1–3). 없으면 0. */
    public static int resumeLine(String raw) {
        String t = normalize(raw);
        if (Lang.en()) {
            var e = MoveWords.RESUME_LINE_EN.matcher(t);
            if (e.find()) return ordinal(e.group(1) != null ? e.group(1) : e.group(2));
            if (!(Lang.has(t, "resume") || t.contains("résumé") || Lang.has(t, "cv"))) return 0;
            e = MoveWords.RESUME_ORDINAL_EN.matcher(t);
            return e.find() ? ordinal(e.group(1)) : 0;
        }
        var m = MoveWords.RESUME_LINE.matcher(t);
        if (m.find()) return ordinal(m.group(1));
        if (!t.contains("이력서")) return 0;
        m = MoveWords.RESUME_ORDINAL.matcher(t);
        return m.find() ? ordinal(m.group(1)) : 0;
    }

    private static int ordinal(String w) {
        if (w.startsWith("첫") || w.startsWith("1") || w.equals("first") || w.equals("one")) return 1;
        if (w.startsWith("두") || w.startsWith("둘") || w.startsWith("2") || w.equals("second") || w.equals("two")) return 2;
        return 3;   // 세·셋·3·마지막, third·three·last
    }

    /** 공백 정리, 영문 소문자화, 길이 절단. */
    public static String normalize(String raw) {
        String t = raw == null ? "" : raw.strip().replaceAll("\\s+", " ");
        var b = new StringBuilder(t.length());
        t.codePoints().forEach(c -> b.appendCodePoint(c < 128 ? Character.toLowerCase(c) : c));
        String out = b.toString();
        return out.length() > GameConfig.PLAYER_LINE_MAX ? out.substring(0, GameConfig.PLAYER_LINE_MAX) : out;
    }

    /** 한국어는 포함 여부, 영어는 낱말 경계를 본다(Lang.has). */
    static boolean containsAny(String t, List<String> words) {
        return Lang.hasAny(t, words);
    }

    /** 면접을 끝내는 말인가. */
    public static boolean isClosing(String raw) {
        return MoveWords.END.matcher(normalize(raw)).find();
    }
}
