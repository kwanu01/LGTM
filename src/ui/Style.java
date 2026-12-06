package ui;

/** 한 줄 전체에 거는 강조. 색 대신 이것만 쓴다. */
enum Style {
    PLAIN(""), BOLD(Ansi.BOLD), DIM(Ansi.DIM), REVERSE(Ansi.REVERSE);

    final String code;

    Style(String code) { this.code = code; }
}
