package ui;

import java.util.regex.Pattern;

/**
 * 흑백 터미널 제어. 글자 효과는 굵기·흐림·반전만 쓴다 (문서 03 §4-2).
 * 바탕은 터미널 설정(PowerShell 창은 파랑)과 상관없이 검정, 글자는 회색으로 칠해 어느 창에서나 같게 보이게 한다.
 */
final class Ansi {
    private Ansi() {}

    static final String ESC = "\033[";
    static final String RESET = ESC + "0m";
    /** 게임 화면의 기본 글자: 효과를 지우고 검정 바탕에 회색 글자. */
    static final String PLAIN = ESC + "0;37;40m";
    static final String BOLD = ESC + "1m";
    static final String DIM = ESC + "2m";
    static final String REVERSE = ESC + "7m";
    static final String CLEAR = ESC + "2J";
    static final String HIDE_CURSOR = ESC + "?25l";
    static final String SHOW_CURSOR = ESC + "?25h";
    static final String ALT_SCREEN_ON = ESC + "?1049h";
    static final String ALT_SCREEN_OFF = ESC + "?1049l";

    private static final Pattern CODE = Pattern.compile("\033\\[[0-9;?]*[A-Za-z]");

    /** 1부터 세는 행·열. */
    static String at(int row, int col) { return ESC + row + ";" + col + "H"; }

    static String strip(String s) { return CODE.matcher(s).replaceAll(""); }
}
