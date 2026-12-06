package ui;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class ConsoleCells {
    private static final Pattern GRAPHEME = Pattern.compile("\\X");
    private ConsoleCells() {}
    static int cell(int cp) {
        int type = Character.getType(cp);
        if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                || type == Character.COMBINING_SPACING_MARK || cp == 0x200d || cp == 0xfe0f
                || cp >= 0x1160 && cp <= 0x11ff)
            return 0;
        if (cp >= 0x1100
                && (cp <= 0x115f || cp >= 0x2e80 && cp <= 0xa4cf || cp >= 0xac00 && cp <= 0xd7a3
                        || cp >= 0xf900 && cp <= 0xfaff || cp >= 0xfe10 && cp <= 0xfe6f
                        || cp >= 0xff01 && cp <= 0xff60 || cp >= 0x1f000 && cp <= 0x1faff
                        || cp >= 0x20000 && cp <= 0x3fffd))
            return 2;
        return 1;
    }
    private static int span(String s) {
        return s.codePoints().map(ConsoleCells::cell).max().orElse(0);
    }
    static int width(String s) {
        var m = GRAPHEME.matcher(s);
        int n = 0;
        while (m.find()) n += span(m.group());
        return n;
    }
    static String clip(String s, int max) {
        var m = GRAPHEME.matcher(s);
        int width = 0, end = 0;
        while (m.find()) {
            width += span(m.group());
            if (width > max)
                break;
            end = m.end();
        }
        return s.substring(0, end);
    }
    static List<String> wrapDialogue(String text, int width) {
        var lines = new ArrayList<String>();
        while (!text.isEmpty()) {
            String fit = clip(text, width);
            if (fit.isEmpty() || fit.length() == text.length()) {
                lines.add(text);
                break;
            }
            int space = fit.lastIndexOf(' ');
            int end = space > fit.length() / 2 ? space : fit.length();
            lines.add(text.substring(0, end).stripTrailing());
            text = text.substring(end).stripLeading();
        }
        return lines;
    }
}
