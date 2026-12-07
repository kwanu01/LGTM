package ui;

import java.util.regex.Pattern;

/**
 * 터미널마다 폭이 달라지는 문자를 화면에 내보내기 전에 바꾼다.
 * 한글 글꼴을 쓰는 Windows 콘솔은 가운뎃점·말줄임표·동그라미를 2칸으로 그리고 역슬래시를 원화 기호로 그린다.
 * Mac 터미널은 같은 문자를 1칸으로 그리므로, 어느 쪽에서도 폭이 같은 문자만 남긴다.
 */
public final class Glyphs {
    private Glyphs() {}

    private static final Pattern MIDDLE_DOT = Pattern.compile("\\s*[\\u00B7\\u2022\\u2219\\u22C5\\u30FB]\\s*");
    private static final Pattern DASH = Pattern.compile("\\s*[\\u2014\\u2015]+\\s*");
    /** 줄 끝의 대시는 말이 끊긴 것이다("I'm ready to—"). 화면에는 말줄임표로 보인다. */
    private static final Pattern END_DASH = Pattern.compile("\\s*[\\u2014\\u2015]+\\s*$");

    /** 폭이 확실한 문자만 남긴 문장. 모델 대사·데이터·입력 모두 이 길을 지난다. */
    public static String plain(String text) {
        if (text == null || text.isEmpty()) return text == null ? "" : text;
        String s = text.replace("…", "...").replace("‥", "..");
        s = MIDDLE_DOT.matcher(s).replaceAll(", ");
        s = END_DASH.matcher(s).replaceAll("...");
        s = DASH.matcher(s).replaceAll(" - ");
        var b = new StringBuilder(s.length());
        s.codePoints().forEach(cp -> {
            String sub = substitute(cp);
            if (sub != null) b.append(sub);
            else if (safe(cp)) b.appendCodePoint(cp);
        });
        return b.toString();
    }

    private static String substitute(int cp) {
        return switch (cp) {
            case 0x2013, 0x2212, 0x2010, 0x2011 -> "-";
            case 0x201C, 0x201D, 0x201E, 0x00AB, 0x00BB -> "\"";
            case 0x2018, 0x2019, 0x201A, 0x2032 -> "'";
            case 0x2192, 0x21D2 -> "->";
            case 0x2190 -> "<-";
            case 0x00D7 -> "x";
            case 0x203B, 0x2605, 0x2606 -> "*";
            case 0x25B8, 0x25B6, 0x25BA -> ">";
            case 0x25CF, 0x25CB, 0x25E6 -> "o";
            case 0x00A0, 0x3000 -> " ";
            case 0x005C -> "/";
            case '\t' -> " ";
            default -> null;
        };
    }

    /**
     * 어느 터미널에서나 폭이 같은 문자: ASCII, 한글(2칸), 한자·전각 기호(2칸), 선 문자(1칸).
     * 선 문자는 이 PC의 한글 콘솔에서 1칸으로 그려지는 것을 확인했다.
     */
    public static boolean safe(int cp) {
        return cp >= 0x20 && cp < 0x7F && cp != 0x5C
            || cp == '\n'
            || cp >= 0x1100 && cp <= 0x11FF            // 첫가끝 한글 자모(조합 중인 글자)
            || cp >= 0xAC00 && cp <= 0xD7A3            // 한글 음절
            || cp >= 0x3131 && cp <= 0x318E            // 한글 호환 자모(ㅋ, ㅠ)
            || cp >= 0x4E00 && cp <= 0x9FFF            // 한자(前)
            || cp >= 0x3008 && cp <= 0x3011            // 「」『』〈〉
            || cp >= 0xFF01 && cp <= 0xFF5E            // 전각 문자
            || cp >= 0x2500 && cp <= 0x257F;           // 선 문자
    }
}
