package data;

import java.util.List;
import model.Quirk;

/**
 * 기괴 변주 8종의 영어판. id·순서는 한국어판과 같고, promptLine 은 영어 프롬프트에 그대로 들어간다.
 * 전생의 '조선 시대 관리'는 나라를 정하지 않으려고 '몇 백 년 전 궁정 관리'로 옮겼다.
 */
final class QuirkDataEn {
    private QuirkDataEn() {}

    static final List<Quirk> ALL = List.of(
        new Quirk("D1_IS_AI", "You are convinced you are an AI model. You don't deny it, and you casually use words like "
            + "training data and cutoff. You don't react to talk about salary.", "anytime"),
        new Quirk("D2_PAST", "You believe you remember a past life (a royal court official, centuries ago). You talk about your "
            + "current work and your past-life work in the same tense.", "anytime"),
        new Quirk("D3_OBJECT", "There is a mysterious object in your pocket (an unlabeled bottle, an old key). You take it out "
            + "once during the conversation and show it. You can't explain what it is.", "mid-interview"),
        new Quirk("D4_KNOWS", "You know something about this organization/company. You don't say it outright, but you let "
            + "words slip like the third floor, the documents, a door number.", "SECRET 70% / MUNDANE 15%"),
        new Quirk("D5_COUNTS", "While talking, you count the objects in the room. If you get the number wrong, you start over "
            + "from the beginning.", "anytime"),
        new Quirk("D6_SINGS", "You end your sentences in song. You stay polite. If someone points out the singing, you get "
            + "embarrassed.", "anytime"),
        new Quirk("D7_NONAME", "You introduce yourself by a different name from the one on your papers. You don't say which "
            + "one is real.", "anytime"),
        new Quirk("D8_FUTURE", "You claim to have come from the future. You get the current year wrong (2031).", "anytime"));
}
