package ai;

/** 면접관 발화 유형 (문서 01 §5). 분류는 어휘 규칙으로 한다. */
public enum MoveType {
    PROBE("디테일 검증"), PRESSURE("압박"), BLUFF("허세"), BAIT("유도·공감"), IDLE("잡담");

    public final String label;

    MoveType(String label) { this.label = label; }
}
