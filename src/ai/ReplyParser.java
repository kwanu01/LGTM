package ai;

import core.GameConfig;
import java.io.IOException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Lang;

/**
 * 모델 응답을 대사로 바꾼다 (문서 02 §8-7). JSON → 정규식 → 실패 시 empty(호출부가 대체 대사).
 * 상태는 Java가 확정하고, 모델이 적은 state 는 로그용이다.
 */
public final class ReplyParser {
    private ReplyParser() {}

    private static final Pattern STATE = Pattern.compile("state\\s*\"?\\s*[:：]\\s*\"?(CALM|NERVOUS|PANIC|ANGRY|BROKEN)");
    private static final Pattern LINE = Pattern.compile("\"line\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)");
    /** 한국어 대사에 섞이면 안 되는 문자(한자·가나·키릴·아랍 등). 4B 모델이 가끔 섞는다. */
    private static final Pattern FOREIGN = Pattern.compile(
        "[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsCyrillic}\\p{IsArabic}\\p{IsThai}\\p{IsDevanagari}]");
    private static final Pattern STAGE = Pattern.compile("\\([^)]*\\)|\\[[^]]*]|\\*[^*]*\\*");
    private static final Pattern LABEL = Pattern.compile("^(지원자|면접관|[가-힣]{2,4})\\s*[:：]\\s*");
    /** 영어 대사에 섞이면 안 되는 문자: 위의 문자에 한글을 더한다. */
    private static final Pattern FOREIGN_EN = Pattern.compile(
        "[\\p{IsHangul}\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsCyrillic}\\p{IsArabic}\\p{IsThai}\\p{IsDevanagari}]");
    /** 영어 이름표: "Applicant:", "Interviewer:", 또는 이름 한두 낱말 뒤의 쌍점("Emily:", "Emily Carter:"). */
    private static final Pattern LABEL_EN = Pattern.compile(
        "^(?:(?i:applicant|interviewer|candidate)|[A-Z][a-z]+(?: [A-Z][a-z]+)?)\\s*:\\s+");

    /** 지금 언어의 문장에 들어가면 안 되는 문자가 섞였는가. */
    static boolean foreign(String s) { return (Lang.en() ? FOREIGN_EN : FOREIGN).matcher(s).find(); }

    /** 지금 언어의 글자가 하나라도 있는가. 한국어는 한글, 영어는 영문자. */
    static boolean written(String s) { return Lang.en() ? s.matches("(?s).*[A-Za-z].*") : s.matches(".*[가-힣].*"); }

    /**
     * 영어 문장 첫머리의 입버릇("To be honest,", "Frankly,", "Truth be told,"). 한국어 LEAD_IN 과 같은 이유로 떼고,
     * 남은 문장의 첫 글자를 대문자로 올린다.
     */
    private static final Pattern LEAD_IN_EN = Pattern.compile(
        "(?:^|(?<=[.!?] ))(?:to be (?:honest|precise|exact|frank)|honestly(?: speaking)?|frankly(?: speaking)?"
        + "|truth be told|to tell (?:you )?the truth|if i'?m (?:being )?honest|the way i see it|in my (?:honest )?opinion"
        + "|personally speaking)\\s*,\\s*", Pattern.CASE_INSENSITIVE);

    /** 영어 입버릇을 떼고 그 자리에서 이어지는 문장의 첫 글자를 대문자로. */
    static String dropLeadInEn(String s) {
        var m = LEAD_IN_EN.matcher(s);
        var b = new StringBuilder();
        int at = 0;
        while (m.find()) {
            b.append(s, at, m.start());
            at = m.end();
            if (at < s.length()) {
                b.append(Character.toUpperCase(s.charAt(at)));
                at++;
            }
        }
        return b.append(s.substring(Math.min(at, s.length()))).toString();
    }

    public static Optional<Reply> parse(String raw) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String line = null;
        AttitudeState state = null;
        try {
            var m = Json.object(raw.strip());
            if (m.get("line") instanceof String s) line = s;
            if (m.get("state") instanceof String s) state = state(s);
        } catch (IOException e) {
            Matcher ms = STATE.matcher(raw);
            if (ms.find()) state = state(ms.group(1));
            Matcher ml = LINE.matcher(raw);
            if (ml.find()) line = ml.group(1).replace("\\\"", "\"").replace("\\n", " ").replace("\\\\", "\\");
        }
        String clean = clean(line);
        return clean == null ? Optional.empty() : Optional.of(new Reply(clean, state));
    }

    private static AttitudeState state(String s) {
        try { return AttitudeState.valueOf(s.strip().toUpperCase()); }
        catch (IllegalArgumentException e) { return null; }
    }

    /** 문장 첫머리의 입버릇("솔직히 말하면", "정확히 말하면", "제가 봤을 땐"). 대사를 어색하게 만들어 뗀다. */
    private static final Pattern LEAD_IN = Pattern.compile(
        "(?:^|(?<=[.!?…] ))(?:(?:솔직히|정확히|사실대로)\\s*(?:말하면|말씀드리면|말씀드리자면|얘기하면)|제가 (?:봤을|볼) 땐)\\s*[,.]?\\s*");

    /** 지원자가 면접관에게 내리는 명령("집중하십시오.")은 되묻는 말("집중해 주시겠습니까?")로 바꾼다. */
    private static final Pattern ORDER = Pattern.compile("(?<![가-힣])(?!수고|안녕)([가-힣]+)하십시오[.!]?");

    /** 자기가 드릴 것을 묻는 말("말씀드립니까?")은 "말씀드려야 합니까?"로 바꾼다. */
    private static final Pattern GIVE_ASK = Pattern.compile("([가-힣])드립니까\\?");

    /**
     * 직전 대사에 있던 문장을 이번 대사에서 뺀다. 같은 사실을 다시 물으면 모델이 앞의 답을 그대로 읽는 일이 잦다.
     * 다 빠지면 null 을 돌려주고, 호출부가 짧은 대사로 잇는다. 짧은 대답("네, 알겠습니다.")은 겹쳐도 둔다.
     */
    public static String dropRepeats(String line, String previous) {
        return dropRepeats(line, previous == null ? java.util.List.of() : java.util.List.of(previous));
    }

    /** 이 면접에서 앞서 한 말 전부와 비교한다. 두 턴 전에 한 말을 다시 읽는 것도 되풀이다. */
    public static String dropRepeats(String line, java.util.List<String> previous) {
        if (line == null || previous.isEmpty()) return line;
        var before = new java.util.ArrayList<String>();
        for (String p : previous) before.addAll(sentences(p));
        var kept = new StringBuilder();
        boolean dropped = false;
        for (String s : sentences(line)) {
            if (key(s).length() >= REPEAT_MIN && before.stream().anyMatch(p -> similar(key(s), key(p)))) {
                dropped = true;
                continue;
            }
            if (!kept.isEmpty()) kept.append(' ');
            kept.append(s);
        }
        if (!dropped) return line;
        return kept.isEmpty() ? null : kept.toString();
    }

    static final int REPEAT_MIN = 10;

    /** 마침표가 문장 끝이 아닌 영어 약어("3 a.m. shift", "Dr. Kim"). 한글 문장에는 걸리지 않는다. */
    private static final String ABBR = "(?<!\\b(?i:a\\.m|p\\.m|mr|mrs|ms|dr|st|jr|sr|vs|e\\.g|i\\.e|u\\.s))";
    /** 한 문장. 말줄임표("지점에서... 3년 동안")와 영어 약어의 마침표는 문장 끝으로 보지 않는다. */
    private static final Pattern SENTENCE = Pattern.compile("\\S.*?(?:(?<!\\.)" + ABBR + "[.!?](?=\\s|$)|$)");
    /** 긴 대사를 줄일 때 쓰는 문장. 영어는 약어와 소수점("3.5")에서 자르지 않는다. */
    private static final Pattern WHOLE = Pattern.compile("[^.!?…]+[.!?…]+");
    private static final Pattern WHOLE_EN = Pattern.compile("\\S.*?" + ABBR + "[.!?…]+(?=\\s|$)");

    private static java.util.List<String> sentences(String s) {
        var out = new java.util.ArrayList<String>();
        var m = SENTENCE.matcher(s);
        while (m.find()) if (!m.group().isBlank()) out.add(m.group().strip());
        return out;
    }

    private static String key(String s) { return s.replaceAll("[^가-힣A-Za-z0-9]", ""); }

    /** 이번 문장(a)이 직전 문장(b)에 들어 있거나, a의 두 글자 묶음 75% 이상이 b에 있으면 같은 말로 본다. */
    static boolean similar(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return false;
        if (b.contains(a) || a.contains(b) && b.length() >= REPEAT_MIN) return true;
        var x = bigrams(a);
        var y = bigrams(b);
        long common = x.stream().filter(y::contains).count();
        return common >= 0.75 * x.size();
    }

    private static java.util.Set<String> bigrams(String s) {
        var out = new java.util.HashSet<String>();
        for (int i = 0; i + 2 <= s.length(); i++) out.add(s.substring(i, i + 2));
        return out;
    }

    /** 지문·이름표·따옴표·이모지·문장 첫머리 입버릇을 걷어 내고, 너무 길면 문장 단위로 줄인다. 못 쓰면 null. */
    public static String clean(String line) {
        if (line == null) return null;
        String s = line.replace('\n', ' ').replace('\r', ' ').strip();
        s = STAGE.matcher(s).replaceAll(" ");
        s = (Lang.en() ? LABEL_EN : LABEL).matcher(s.strip()).replaceFirst("");
        s = s.replaceAll("^[\"'“”‘’「」]+|[\"'“”‘’「」]+$", "");
        var b = new StringBuilder();
        s.codePoints().filter(c -> c < 0x1F000 && !(c >= 0x2600 && c <= 0x27BF) && c != 0xFE0F).forEach(b::appendCodePoint);
        s = b.toString().replaceAll("[#*_`]", "").replaceAll("\\s+", " ").strip();
        if (Lang.en()) {
            s = dropLeadInEn(s).strip();
        } else {
            s = LEAD_IN.matcher(s).replaceAll("").strip();
            s = ORDER.matcher(s).replaceAll("$1해 주시겠습니까?");
            s = GIVE_ASK.matcher(s).replaceAll("$1드려야 합니까?");
        }
        if (s.isEmpty() || foreign(s)) return null;
        if (!written(s)) return null;
        int max = Lang.en() ? GameConfig.REPLY_MAX_EN : GameConfig.REPLY_MAX;
        if (s.length() > max) s = firstSentences(s, max);
        return s == null || s.isBlank() ? null : s;
    }

    /** 앞에서부터 문장을 붙여 max 안에 들어가는 만큼만. 한 문장도 안 들어가면 null. */
    static String firstSentences(String s, int max) {
        var m = (Lang.en() ? WHOLE_EN : WHOLE).matcher(s);
        var b = new StringBuilder();
        while (m.find()) {
            String next = m.group().strip();
            if (b.length() + next.length() + 1 > max) break;
            if (!b.isEmpty()) b.append(' ');
            b.append(next);
        }
        return b.isEmpty() ? null : b.toString();
    }

    /** 플레이어 발화는 따옴표 안의 데이터로만 들어간다: 괄호·줄바꿈 제거, 200자 절단. */
    public static String sanitizePlayer(String raw) {
        if (raw == null) return "";
        String s = raw.replaceAll("[{}\\[\\]]", " ").replace('"', '\'').replaceAll("[\\r\\n\\t]+", " ")
            .replaceAll("\\s+", " ").strip();
        return s.length() > GameConfig.PLAYER_LINE_MAX ? s.substring(0, GameConfig.PLAYER_LINE_MAX) : s;
    }

    /** 보고서 한 줄 평 검사. */
    public static Optional<String> parseComment(String raw) {
        if (raw == null) return Optional.empty();
        String s = raw.strip().split("\\R", 2)[0];
        s = s.replaceAll("^[\"'“”‘’]+|[\"'“”‘’]+$", "").strip();
        if (s.isEmpty() || s.length() > (Lang.en() ? 90 : 32) || foreign(s) || !written(s))
            return Optional.empty();
        return Optional.of(s);
    }
}
