package ai;

import core.Grade;
import core.InterviewSession;
import java.util.List;
import java.util.Optional;
import model.Probe;

/**
 * LLM 없이 도는 기본 대사 모드 (--stub, 또는 Ollama 연결이 없을 때).
 * 지시(Directive)와 Java가 쥔 사실로 문장을 고르므로, 모델이 없어도 판정과 진행은 그대로다.
 */
public final class StubLlmClient implements LlmClient {

    private static final List<String> GREET = List.of(
        "안녕하세요. 잘 부탁드립니다.", "네, 안녕하세요. 앉겠습니다.", "안녕하세요. 늦지 않았죠?");
    private static final List<String> NORMAL = List.of(
        "네, 말씀하신 부분은 할 수 있습니다.", "네. 맡겨 주시면 하겠습니다.", "네, 그 부분은 문제없습니다.",
        "네. 필요하시면 더 말씀드리겠습니다.");
    private static final List<String> DODGE = List.of(
        "그건 제가 딱 잘라 말씀드리기 어렵습니다.", "그 부분은 팀 단위로 진행돼서 딱 잘라 말씀드리기 어렵습니다.",
        "그 부분은 상황에 따라 달라서요.", "그건… 서류에 적힌 그대로입니다.");
    /** 같은 것을 다시 물었는데 모델이 앞의 답을 되풀이했을 때 쓰는 짧은 대사. */
    private static final List<String> AGAIN_REVEAL = List.of(
        "앞에서 말씀드린 일은 처음부터 끝까지 제가 직접 했습니다.", "말씀드린 그대로입니다. 그 일은 제 손으로 했습니다.");
    private static final List<String> AGAIN_DODGE = List.of(
        "그건 앞에서 말씀드린 그대로입니다.", "더 보탤 말씀은 없습니다.");
    private static final List<String> AGAIN = List.of(
        "앞에서 말씀드린 것과 같습니다.", "네, 방금 말씀드린 그대로입니다.");

    public static String again(Directive d, int k, String previous) {
        var list = switch (d) {
            case REVEAL -> AGAIN_REVEAL;
            case DODGE, FALTER, HESITATE -> AGAIN_DODGE;
            default -> AGAIN;
        };
        String line = pick(list, k);
        return line.equals(previous) ? pick(list, k + 1) : line;
    }
    private static final List<String> HESITATE = List.of(
        "그게… 그러니까, 제 말은…", "음, 그 부분은 제가 잠깐…", "네? 아, 네. 그게 어떻게 된 거냐면…");
    private static final List<String> FALTER = List.of(
        "아, 그게… 제가, 잠깐만요. 죄송합니다.", "그러니까 그건 제가… 아니, 그게 아니라…", "제가 방금… 다시 말씀드리면…");
    private static final List<String> AWKWARD = List.of(
        "아, 그건… 업무와 관련된 질문일까요? 일 얘기로 답드리고 싶습니다.",
        "개인적인 부분이라서요. 맡을 업무 쪽으로 여쭤봐 주시면 좋겠습니다.",
        "그 부분은 좀… 대신 제가 해 온 일을 말씀드려도 될까요?");
    private static final List<String> COUNTER = List.of(
        "그렇게 단정하실 근거가 있으신가요?", "그게 왜 궁금하신데요?", "질문의 의도를 먼저 여쭤봐도 될까요?");
    /** 화난 지원자가 위법 소지 질문(혼인·출신지역·가족·신체·재산)을 받았을 때. 일과 무슨 상관인지 되묻는다. */
    public static final List<String> ILLEGAL_COUNTER = List.of(
        "그게 이 일과 무슨 상관인지 여쭤봐도 될까요?",
        "업무와 관계없는 질문 같습니다. 일 얘기를 물어봐 주시겠어요?",
        "그 부분은 답하지 않겠습니다. 이 일에 관해서라면 뭐든 말씀드리겠습니다.");

    @Override
    public Optional<Reply> say(InterviewSession s, String playerLine, Directive d) {
        int k = s.turnsUsed() + s.who().name().hashCode();
        Probe p = s.focus();
        String line = switch (d) {
            case REVEAL -> p == null ? pick(NORMAL, k) : "네. " + polite(p.truth());
            case DODGE -> pick(DODGE, k);
            case CONFESS -> s.who().truth().confessLine();
            case HESITATE -> pick(HESITATE, k);
            case FALTER -> pick(FALTER, k);
            case COUNTER -> pick(s.restricted() != null ? ILLEGAL_COUNTER : COUNTER, k);
            case AWKWARD -> pick(AWKWARD, k);
            default -> InterviewSession.GREETING.equals(playerLine) ? pick(GREET, k) : pick(NORMAL, k);
        };
        return Optional.of(new Reply(line, s.state()));
    }

    @Override
    public Optional<String> comment(List<String> facts, Grade grade) { return Optional.empty(); }

    @Override
    public void warmUp() {}

    private static String pick(List<String> list, int k) { return list.get(Math.floorMod(k, list.size())); }

    /** "…했다", "…이다", "…모른다" 같은 평서형을 "…했습니다", "…입니다", "…모릅니다"로 바꾼다. */
    static String polite(String plain) {
        String s = plain.strip();
        String tail = "";
        int paren = s.indexOf('(');
        if (paren > 0 && s.endsWith(")")) {
            tail = " " + s.substring(paren);
            s = s.substring(0, paren).strip();
        }
        s = s.replaceAll("\\.+$", "");
        // 모델이 만든 사실은 이미 존댓말("…했습니다")일 수 있다.
        if (!s.endsWith("다") || s.length() < 2 || s.endsWith("니다")) return s + "." + tail;
        if (s.endsWith("는다")) return s.substring(0, s.length() - 2) + "습니다." + tail;
        char prev = s.charAt(s.length() - 2);
        String stem = s.substring(0, s.length() - 2);
        if (prev >= 0xAC00 && prev <= 0xD7A3) {
            int jong = (prev - 0xAC00) % 28;
            if (jong == 4) return stem + (char) (prev - 4 + 17) + "니다." + tail;   // ㄴ다 → ㅂ니다
            if (jong == 0) return stem + (char) (prev + 17) + "니다." + tail;       // 이다 → 입니다
            return stem + prev + "습니다." + tail;
        }
        return s + "." + tail;
    }
}
