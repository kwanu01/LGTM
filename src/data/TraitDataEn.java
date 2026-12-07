package data;

import java.util.List;
import model.Trait;

/**
 * 말투·성격 13종의 영어판. id·순서·수치는 한국어판과 같다. styleText 는 영어 프롬프트에 그대로 들어가는, 이 사람이 답하는 방식이다.
 * 한국어판처럼 '모든 질문', '먼저 되묻는다' 같은 단정은 쓰지 않고, 언제 드러낼지는 모델이 대화를 보고 정한다.
 * 한국어의 해요체·하십시오체는 영어의 말투(register) 설명으로 옮겼다.
 */
final class TraitDataEn {
    private TraitDataEn() {}

    private static final String RELAXED = "polite but relaxed";
    private static final String FORMAL = "polite and formal";

    static final List<Trait> ALL = List.of(
        new Trait("B1_BLOW", "Show-off",
            "Always at ease, and exaggerates their own experience. Talks it up even more when the other person seems doubtful. "
            + "Talks about things they don't know as if they do.",
            1.2, 85, 1.0, 0.4, RELAXED),
        new Trait("B2_MUTE", "Taciturn",
            "Barely talks. Answers in one sentence and stops there. Doesn't show emotion. Slow to answer.",
            1.3, 60, 0.3, 0.3, RELAXED),
        new Trait("B5_LOGIC", "Logic barrage",
            "When a question is vague, pins down what it means before going on. Points out premises that don't hold up. "
            + "Likes to talk in numbers and conditions.",
            1.4, 80, 1.2, 0.3, FORMAL),
        new Trait("B6_OBLIV", "Oblivious",
            "Sometimes tacks an unrelated story onto an answer, whatever came to mind. Bad at reading the room. Means no harm.",
            1.0, 50, 1.1, 0.5, RELAXED),
        new Trait("B8_HOSTILE", "Combative",
            "When a question's intent seems suspect, asks why it's being asked. Stays polite while pushing back coolly.",
            0.7, 75, 0.9, 0.2, RELAXED),
        new Trait("B9_SENTI", "Sob story",
            "Tells their own story at length. Sounds close to tears. Good at reading other people's feelings.",
            0.8, 40, 1.4, 1.0, RELAXED),
        new Trait("B10_CORP", "Corporate-speak",
            "Talks like a report. Leads with the conclusion. Doesn't talk about personal feelings.",
            1.1, 55, 1.0, 0.3, FORMAL),
        new Trait("B11_FAST", "Snap answers",
            "Answers before the question is even over. Short and firm. Doesn't take back what they've said.",
            1.0, 65, 0.6, 0.4, RELAXED),
        new Trait("B12_OBS", "Observer",
            "Sizes the other person up before speaking. Checks once when a question is unclear. Speaks precisely.",
            1.2, 70, 0.5, 0.5, FORMAL),
        new Trait("B13_FRIENDLY", "Friendly",
            "Talks easily even with people they've just met. Mixes in a light joke now and then and goes along with what the "
            + "interviewer says. Doesn't get nervous easily.",
            1.3, 65, 1.3, 1.0, RELAXED),
        new Trait("B14_EAGER", "Eager",
            "How much they want this job comes through when they talk. Speaks fast and with energy. Volunteers to take things on.",
            1.1, 75, 1.3, 0.8, FORMAL),
        new Trait("B15_EASY", "Laid-back",
            "Unhurried, speaks clearly and steadily. Laughs off awkward questions. Hard to rattle.",
            1.5, 65, 0.8, 0.7, RELAXED),
        new Trait("B16_LEAD", "Take-charge",
            "Starts with a plan for how they'd do the job. Gives examples of what they changed at past workplaces and suggests "
            + "what they'd change here.",
            1.3, 85, 1.1, 0.5, FORMAL));
}
