package model;

/** 대화 중 찍히는 단서. source 는 화면 표시와 등급 계산에 쓰인다. */
public record ClueMark(Type type, String claim, int turn) {
    public enum Type {
        MISMATCH("모순"), GEM("진가"), PRESSURE_HIT("압박 적중"), BLUFF_HIT("허세 적중"), CONFESSION("자백");

        public final String label;
        Type(String label) { this.label = label; }
    }

    public boolean counts() { return type == Type.MISMATCH || type == Type.GEM; }
}
