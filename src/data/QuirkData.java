package data;

import java.util.List;
import java.util.Set;
import model.Lang;
import model.Quirk;

/** 기괴 변주 8종과 금지 조합 (문서 02 §4). */
public final class QuirkData {
    private QuirkData() {}

    private static final List<Quirk> KO = List.of(
        new Quirk("D1_IS_AI", "당신은 자신이 AI 모델이라고 확신한다. 부정하지 않고, 학습 데이터·컷오프 같은 말을 자연스럽게 쓴다. 급여 이야기에는 반응하지 않는다.", "아무 때나"),
        new Quirk("D2_PAST", "당신은 전생(조선 시대 관리)을 기억한다고 믿는다. 현재 일과 전생 일을 같은 문법으로 말한다.", "아무 때나"),
        new Quirk("D3_OBJECT", "주머니에 정체불명의 물건(라벨 없는 병, 낡은 열쇠)이 있다. 대화 중 한 번 꺼내서 보여준다. 설명은 못 한다.", "면접 중반"),
        new Quirk("D4_KNOWS", "당신은 이 기관/회사에 대해 뭔가 알고 있다. 구체적으로 말하지 않지만, 3층·서류·문 번호 같은 단어를 흘린다.", "SECRET 70% / MUNDANE 15%"),
        new Quirk("D5_COUNTS", "말하다가 방 안의 사물을 센다. 숫자가 틀리면 처음부터 다시 센다.", "아무 때나"),
        new Quirk("D6_SINGS", "말끝을 노래로 맺는다. 존댓말은 유지한다. 노래를 지적받으면 부끄러워한다.", "아무 때나"),
        new Quirk("D7_NONAME", "서류상 이름과 다르게 자신을 소개한다. 어느 쪽이 진짜인지는 말하지 않는다.", "아무 때나"),
        new Quirk("D8_FUTURE", "미래에서 왔다고 주장한다. 현재 연도를 틀리게 말한다(2031년).", "아무 때나"));

    /** 지금 언어의 변주 표(영어판은 QuirkDataEn). */
    public static final List<Quirk> ALL = Lang.list(KO, QuirkDataEn.ALL);

    /** 함께 붙으면 안 되는 조합. 진실 id 또는 성격 id 와 짝을 이룬다. */
    private static final Set<String> FORBIDDEN = Set.of(
        "D1_IS_AI+C2_AI_RESUME", "D2_PAST+B10_CORP", "D8_FUTURE+C5_FRAUD_CRED");

    public static boolean allowed(String quirkId, String traitId, String truthId) {
        return !FORBIDDEN.contains(quirkId + "+" + traitId) && !FORBIDDEN.contains(quirkId + "+" + truthId);
    }

    public static Quirk byId(String id) { return byId(id, Lang.now()); }

    /** 정한 언어의 표에서 찾는다. */
    public static Quirk byId(String id, Lang lang) {
        return Lang.in(lang, ALL).stream().filter(q -> q.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(id));
    }
}
