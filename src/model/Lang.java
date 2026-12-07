package model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractList;
import java.util.List;
import java.util.Locale;
import java.util.RandomAccess;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 게임 언어(2026-12-07 사용자 선택). 타이틀의 언어 줄에서 고르고, 고른 언어는 게임 폴더의 lgtm.lang 에 적어 다음에도 쓴다.
 * 처음 켤 때는 컴퓨터 언어를 따른다. 언어는 타이틀에서만 바뀌므로 한 면접 안에서는 늘 같다.
 * 데이터 표는 list()·pattern()으로 두 언어의 내용을 한 이름에 담고, 읽을 때마다 지금 언어의 내용을 돌려준다.
 */
public enum Lang {
    KO("ko", "한국어"), EN("en", "English");

    public final String code;
    /** 타이틀 언어 줄의 이름. 그 언어로 적는다. */
    public final String label;

    private static volatile Lang current = KO;

    Lang(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static Lang now() { return current; }

    public static void set(Lang lang) { current = lang; }

    public static boolean en() { return current == EN; }

    /** 지금 언어의 문장. */
    public static String t(String ko, String en) { return current == EN ? en : ko; }

    /** 지금 언어의 값. */
    public static <T> T pick(T ko, T en) { return current == EN ? en : ko; }

    /** 두 언어의 목록을 한 이름으로. 읽을 때마다 지금 언어의 목록을 본다. List.copyOf 로 옮기면 그때의 언어로 굳는다. */
    public static <T> List<T> list(List<T> ko, List<T> en) { return new Switch<>(List.copyOf(ko), List.copyOf(en)); }

    /** list() 로 만든 목록이면 그 언어의 목록, 아니면 그대로. 지금 언어와 다른 언어의 표를 읽을 때 쓴다. */
    public static <T> List<T> in(Lang lang, List<T> list) {
        return list instanceof Switch<T> s ? (lang == EN ? s.en : s.ko) : list;
    }

    /** 두 언어의 정규식을 한 이름으로. en 이 null 이면 영어에서는 아무것에도 맞지 않는다. */
    public static Rx pattern(Pattern ko, Pattern en) { return new Rx(ko, en); }

    /** "ko", "en", "English" 등. 모르면 null. */
    public static Lang parse(String text) {
        if (text == null) return null;
        String t = text.strip().toLowerCase(Locale.ROOT);
        for (Lang l : values()) if (t.equals(l.code) || t.equals(l.label.toLowerCase(Locale.ROOT))) return l;
        return null;
    }

    /** 컴퓨터 언어. 한국어가 아니면 영어. */
    public static Lang system() {
        return "ko".equals(Locale.getDefault().getLanguage()) ? KO : EN;
    }

    /** 지난번에 고른 언어. 기록이 없거나 읽을 수 없으면 컴퓨터 언어. */
    public static Lang load(Path file) {
        try {
            if (file != null && Files.isRegularFile(file)) {
                Lang l = parse(Files.readString(file, StandardCharsets.UTF_8));
                if (l != null) return l;
            }
        } catch (IOException | RuntimeException ignored) {
        }
        return system();
    }

    /** 고른 언어를 적어 둔다. 쓸 수 없는 폴더면 조용히 넘어간다(다음에는 컴퓨터 언어로 뜬다). */
    public static void save(Path file, Lang lang) {
        if (file == null) return;
        try {
            Files.writeString(file, lang.code + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
        }
    }

    /**
     * 낱말이 문장에 들어 있는가. 한국어에서는 그대로 포함 여부다.
     * 영어에서는 영문 낱말의 앞뒤가 다른 영문자·숫자에 붙어 있으면 다른 낱말로 본다("how"는 "show"에 걸리지 않는다).
     * 네 글자 이상이고 글자로 끝나는 낱말은 뒤에 붙는 꼴("manage" → "managed", "managing")을 받는다. 대소문자는 가리지 않는다.
     */
    public static boolean has(String text, String word) {
        if (text == null || word == null || word.isEmpty()) return false;
        String t = text.toLowerCase(Locale.ROOT), w = word.toLowerCase(Locale.ROOT);
        if (current != EN) return t.contains(w);
        boolean stem = w.length() >= 4 && Character.isLetter(w.charAt(w.length() - 1));
        for (int i = t.indexOf(w); i >= 0; i = t.indexOf(w, i + 1)) {
            int end = i + w.length();
            boolean left = i == 0 || !alnum(t.charAt(i - 1)) || !alnum(w.charAt(0));
            boolean right = end >= t.length() || !alnum(t.charAt(end)) || !alnum(w.charAt(w.length() - 1)) || stem;
            if (left && right) return true;
        }
        return false;
    }

    /** 목록의 낱말 중 하나라도 들어 있는가(has). */
    public static boolean hasAny(String text, List<String> words) {
        for (String w : words) if (has(text, w)) return true;
        return false;
    }

    private static boolean alnum(char c) { return c < 128 && Character.isLetterOrDigit(c); }

    /** 지금 언어의 목록을 보여 주는 목록. */
    private static final class Switch<T> extends AbstractList<T> implements RandomAccess {
        private final List<T> ko, en;

        Switch(List<T> ko, List<T> en) {
            this.ko = ko;
            this.en = en;
        }

        private List<T> now() { return current == EN ? en : ko; }

        @Override public T get(int index) { return now().get(index); }

        @Override public int size() { return now().size(); }
    }

    /** 지금 언어의 정규식. Pattern 처럼 matcher() 로 쓴다. */
    public static final class Rx {
        private static final Pattern NEVER = Pattern.compile("(?!)");
        private final Pattern ko, en;

        Rx(Pattern ko, Pattern en) {
            this.ko = ko == null ? NEVER : ko;
            this.en = en == null ? NEVER : en;
        }

        public Pattern pattern() { return current == EN ? en : ko; }

        public Matcher matcher(CharSequence text) { return pattern().matcher(text); }
    }
}
