package ai;

/** 이번 턴 대사 지시. 상태 × 발화 유형으로 Java가 정한다 (문서 02 §8-4). */
public enum Directive {
    NORMAL("평소 말투로 답한다."),
    HESITATE("답을 고르지 못하고 말끝을 흐린다. 질문의 일부만 답한다."),
    FALTER("문장을 끝내지 못한다. 스스로 정정하거나 말을 바꾼다."),
    COUNTER("질문의 의도를 되묻고, 존댓말로 서늘하게 반격한다."),
    CONFESS("숨기고 있던 것을 말한다. 변명하지 않고 사실만 말한다."),
    DODGE("핵심을 피한다. 구체적인 숫자나 사실 없이 돌려 말한다."),
    REVEAL("구체적인 숫자·이름·과정을 말한다. 자랑하지 않고 담담하게."),
    AWKWARD("직무와 관계없는 사적인 질문에 곤란해하며 짧게 넘기고, 직무 이야기로 돌린다.");

    public final String behavior;

    Directive(String behavior) { this.behavior = behavior; }
}
