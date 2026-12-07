package data;

import java.util.List;
import model.Lang;
import model.Trait;

/**
 * 말투·성격 13종 (문서 02 §2에서 움츠러드는 3종을 빼고 자신감 있는 4종을 더했다). styleText 는 프롬프트에 그대로 들어간다.
 * 성격은 답하는 방식이다. '모든 질문', '먼저 되묻는다'처럼 단정하지 않는다. 언제 드러낼지는 모델이 대화를 보고 정한다.
 */
public final class TraitData {
    private TraitData() {}

    private static final String HAEYO = "존댓말(해요체)";
    private static final String HASIPSIO = "존댓말(하십시오체)";

    private static final List<Trait> KO = List.of(
        new Trait("B1_BLOW", "허세형",
            "항상 여유 있고, 자기 경험을 과장해서 말한다. 상대가 의심하면 더 크게 말한다. 모르는 것도 아는 것처럼 말한다.",
            1.2, 85, 1.0, 0.4, HAEYO),
        new Trait("B2_MUTE", "과묵형",
            "거의 말하지 않는다. 한 문장으로 답하고 끝낸다. 감정을 표현하지 않는다. 대답이 늦다.",
            1.3, 60, 0.3, 0.3, HAEYO),
        new Trait("B5_LOGIC", "논리폭격형",
            "질문의 말이 모호하면 무슨 뜻인지 짚고 넘어간다. 앞뒤가 맞지 않는 전제는 지적한다. 숫자와 조건으로 말하기를 좋아한다.",
            1.4, 80, 1.2, 0.3, HASIPSIO),
        new Trait("B6_OBLIV", "눈치없음형",
            "답하다가 생각난 엉뚱한 이야기를 덧붙일 때가 있다. 분위기를 잘 못 읽는다. 악의는 없다.",
            1.0, 50, 1.1, 0.5, HAEYO),
        new Trait("B8_HOSTILE", "공격형",
            "의도가 의심스러운 질문에는 왜 묻는지 되묻는다. 존댓말을 지키면서 서늘하게 받아친다.",
            0.7, 75, 0.9, 0.2, HAEYO),
        new Trait("B9_SENTI", "감성팔이형",
            "자기 사연을 길게 말한다. 눈물이 가까운 목소리. 남의 감정을 잘 읽는다.",
            0.8, 40, 1.4, 1.0, HAEYO),
        new Trait("B10_CORP", "회사말투형",
            "보고서처럼 말한다. 결론부터 말한다. 개인 감정을 말하지 않는다.",
            1.1, 55, 1.0, 0.3, HASIPSIO),
        new Trait("B11_FAST", "즉답형",
            "질문이 끝나기 전에 답한다. 짧고 단호하다. 한 번 말한 것을 안 바꾼다.",
            1.0, 65, 0.6, 0.4, HAEYO),
        new Trait("B12_OBS", "관찰형",
            "상대를 살피고 나서 말한다. 질문이 애매하면 한 번 확인한다. 말이 정확하다.",
            1.2, 70, 0.5, 0.5, HASIPSIO),
        new Trait("B13_FRIENDLY", "붙임성형",
            "처음 보는 사람에게도 편하게 말한다. 가벼운 농담을 한마디씩 섞고, 면접관의 말에 맞장구를 친다. 잘 긴장하지 않는다.",
            1.3, 65, 1.3, 1.0, HAEYO),
        new Trait("B14_EAGER", "열정형",
            "이 일을 하고 싶다는 마음이 말에 묻어난다. 말이 빠르고 힘이 있다. 맡겨 주면 하겠다고 먼저 나선다.",
            1.1, 75, 1.3, 0.8, HASIPSIO),
        new Trait("B15_EASY", "느긋형",
            "서두르지 않고 또박또박 말한다. 곤란한 질문도 웃으며 받아넘긴다. 쉽게 흔들리지 않는다.",
            1.5, 65, 0.8, 0.7, HAEYO),
        new Trait("B16_LEAD", "주도형",
            "일을 어떻게 하겠다는 계획부터 말한다. 이전 일터에서 바꾼 것을 예로 들고, 들어가면 바꿀 것을 제안한다.",
            1.3, 85, 1.1, 0.5, HASIPSIO));

    /** 지금 언어의 성격 표(영어판은 TraitDataEn). */
    public static final List<Trait> ALL = Lang.list(KO, TraitDataEn.ALL);

    public static Trait byId(String id) { return byId(id, Lang.now()); }

    /** 정한 언어의 표에서 찾는다. 미리 써 둔 지원자 묶음은 언어마다 따로 읽는다. */
    public static Trait byId(String id, Lang lang) {
        return Lang.in(lang, ALL).stream().filter(t -> t.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(id));
    }
}
