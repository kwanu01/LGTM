package ui;

/**
 * 화면 한 줄을 표시 폭(한글 2칸) 기준으로 조립한다. 잘라내기와 채우기는 모두 칸 단위로 한다.
 */
final class Row {
    private final StringBuilder out = new StringBuilder();
    private int width;

    /** 글자를 그대로 붙인다(테두리 문자 등). */
    Row add(String text) {
        out.append(text);
        width += ConsoleCells.width(text);
        return this;
    }

    /**
     * max 칸 안으로 잘라서 붙이고, 남는 칸은 공백으로 채운다.
     * 글자 효과는 앞 공백 뒤에서 켠다. 굴림체 같은 한글 글꼴은 세로선(│)의 획을 다음 칸 왼쪽 끝에 그리는데,
     * 바로 다음 칸에서 효과가 바뀌면 콘솔이 그 칸을 새로 칠하면서 세로선이 지워진다.
     */
    Row cell(String text, int max, Style style) {
        String fit = ConsoleCells.clip(text == null ? "" : text, Math.max(0, max));
        int used = ConsoleCells.width(fit);
        String body = fit.stripLeading();
        if (style != Style.PLAIN && !body.isEmpty())
            out.append(fit, 0, fit.length() - body.length()).append(style.code).append(body).append(Ansi.PLAIN);
        else out.append(fit);
        out.append(" ".repeat(Math.max(0, max - used)));
        width += max;
        return this;
    }

    Row cell(String text, int max) { return cell(text, max, Style.PLAIN); }

    int width() { return width; }

    @Override
    public String toString() { return out.toString(); }

    static String repeat(String unit, int n) { return unit.repeat(Math.max(0, n)); }
}
