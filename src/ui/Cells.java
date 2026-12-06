package ui;

/**
 * 이식한 ConsoleCells(패키지 전용)를 다른 패키지와 검사에서 쓰기 위한 창구.
 * 한글은 2칸, 결합 문자는 0칸으로 센다.
 */
public final class Cells {
    private Cells() {}

    public static int width(String s) { return ConsoleCells.width(s); }

    public static String clip(String s, int max) { return ConsoleCells.clip(s, max); }
}
