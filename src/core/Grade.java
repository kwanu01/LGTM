package core;

/** 종합 등급 (문서 01 §8-2). */
public enum Grade {
    S(88), A(76), B(64), C(52), D(40), F(0);

    public final int min;

    Grade(int min) { this.min = min; }

    public static Grade of(double score) {
        for (Grade g : values()) if (score >= g.min) return g;
        return F;
    }

    /** 한 단계 아래. F 는 그대로. */
    public Grade lower() { return this == F ? F : values()[ordinal() + 1]; }
}
