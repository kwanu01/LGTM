package ai;

import model.Lang;

/** 이번 턴 대사 지시. 상태 × 발화 유형으로 Java가 정한다 (문서 02 §8-4). */
public enum Directive {
    NORMAL("평소 말투로 답한다.", "Answer the way you normally would."),
    HESITATE("답을 고르지 못하고 말끝을 흐린다. 질문의 일부만 답한다.",
        "You can't settle on an answer and trail off. Answer only part of the question."),
    FALTER("문장을 끝내지 못한다. 스스로 정정하거나 말을 바꾼다.",
        "You can't finish your sentences. You correct yourself or change what you are saying."),
    COUNTER("질문의 의도를 되묻고, 존댓말로 서늘하게 반격한다.",
        "Ask what the question is getting at and push back, politely but coldly."),
    CONFESS("숨기고 있던 것을 말한다. 변명하지 않고 사실만 말한다.",
        "Say what you have been hiding. No excuses, only the facts."),
    DODGE("핵심을 피한다. 구체적인 숫자나 사실 없이 돌려 말한다.",
        "Avoid the point. Talk around it without specific numbers or facts."),
    REVEAL("구체적인 숫자·이름·과정을 말한다. 자랑하지 않고 담담하게.",
        "Give specific numbers, names and steps. Plainly, without bragging."),
    AWKWARD("직무와 관계없는 사적인 질문에 곤란해하며 짧게 넘기고, 직무 이야기로 돌린다.",
        "A personal question unrelated to the job makes you uncomfortable. Move past it briefly and steer back to the job.");

    private final String behavior, enBehavior;

    Directive(String behavior, String enBehavior) {
        this.behavior = behavior;
        this.enBehavior = enBehavior;
    }

    /** 프롬프트의 이번 턴 지시. */
    public String behavior() { return Lang.t(behavior, enBehavior); }
}
