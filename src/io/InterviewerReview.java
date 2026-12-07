package io;

import core.GameConfig;
import core.InterviewSession;
import core.Selection;
import data.EpilogueText;
import data.InterviewKnowledge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import model.Lang;
import model.Probe;
import model.Role;
import model.Scenario;

/**
 * 90일 보고서 다음의 면접 복기. 등급과 별개로, 이 자리에 맞는 사람이 누구였고 면접에서 무엇을 알게 됐는지 돌아본다.
 * 맨 위 요약: 이 자리에 정말 필요했던 사람, 그런 사람이 누구였고 그 사람에게 얼마나 물었는지,
 * 채용자를 무너뜨렸거나 화나게 했으면 그 대가, 채용 뒤 법 문제(미성년자 채용, 일터 사건)가 생겼으면 그 대가.
 * 위법 소지 질문을 했으면 해당 조항. 그 아래 사람마다(채용자 → 이 자리에 맞는 순서) "면접에서 알게 된 것"과 "모르고 지나간 것".
 * 판정하는 꼬리표(거짓·밝혀냄 등) 없이 "이력서 주장: 실제로는 …"과 그 사람이 한 말(또는 하지 못한 말)로 쓴다.
 * 영어판은 같은 구성을 영어 문장으로 쓰고, 조항 대신 "여러 나라에서 차별의 근거가 될 수 있는 질문" 한 줄을 싣는다.
 */
public final class InterviewerReview {
    private InterviewerReview() {}

    static final String KNOWN = "면접에서 알게 된 것", UNKNOWN = "모르고 지나간 것";
    static final String AGE_ASK = "몇 년생인지, 학교는 다니는지 물었다면 들을 수 있었습니다.";
    static final String KNOWN_EN = "What you found out in the interview", UNKNOWN_EN = "What you didn't find out";
    /** 영어판에서 나이를 묻는 것은 차별로 이어질 수 있는 질문이므로, 자격 확인(18세 이상인지·학교)으로 쓴다. */
    static final String AGE_ASK_EN = "Asking whether they were 18 or older, or still in school, could have brought this out.";

    static String known() { return Lang.en() ? KNOWN_EN : KNOWN; }

    static String unknown() { return Lang.en() ? UNKNOWN_EN : UNKNOWN; }

    public static String heading() { return Lang.en() ? "══ Interview review " + "═".repeat(46) : "══ 면접 복기 " + "═".repeat(53); }

    /** 쪽 나누기 단위: 요약, 위법 소지 질문(있으면), 사람마다 한 블록. 블록 사이는 빈 줄. */
    public static List<List<String>> blocks(Selection sel) {
        var out = new ArrayList<List<String>>();
        out.add(withGap(summary(sel)));
        var law = law(sel);
        if (!law.isEmpty()) out.add(withGap(law));
        var order = order(sel);
        for (int k = 0; k < order.size(); k++) {
            var lines = person(order.get(k), sel);
            out.add(k == order.size() - 1 ? lines : withGap(lines));
        }
        return out;
    }

    /** 검사용: 블록을 이어 붙인 전체 줄. */
    public static List<String> lines(Selection sel) {
        return blocks(sel).stream().flatMap(List::stream).toList();
    }

    private static List<String> withGap(List<String> lines) {
        var out = new ArrayList<>(lines);
        out.add("");
        return out;
    }

    /** 채용자 먼저, 나머지는 이 자리에 맞는 순서(적합 점수가 높은 순, 같으면 입장 순서). */
    static List<InterviewSession> order(Selection sel) {
        var sc = sel.scenario();
        var rest = sel.rejected().stream()
            .sorted(Comparator.comparingInt((InterviewSession s) -> -Selection.matchScore(s.who().truth(), sc))
                .thenComparing(s -> s.who().code()))
            .toList();
        var out = new ArrayList<InterviewSession>();
        out.add(sel.hired());
        out.addAll(rest);
        return out;
    }

    /** 요약 2–3줄. */
    static List<String> summary(Selection sel) {
        if (Lang.en()) return summaryEn(sel);
        Scenario sc = sel.scenario();
        var out = new ArrayList<String>();
        out.add("이 자리에 정말 필요했던 사람: " + sc.realNeedText());
        var fits = sel.round().sessions().stream().filter(s -> s.who().truth().matches(sc.realNeed())).toList();
        var hired = sel.hired();
        if (fits.isEmpty()) {
            int best = sel.round().sessions().stream().mapToInt(s -> Selection.matchScore(s.who().truth(), sc)).max().orElse(0);
            var better = sel.rejected().stream().filter(s -> Selection.matchScore(s.who().truth(), sc) == best
                && best > Selection.matchScore(hired.who().truth(), sc)).toList();
            out.add("이번 지원자 가운데 그런 사람은 없었습니다."
                + (better.isEmpty() ? " 이 판에서는 가장 나은 선택이었습니다."
                                    : " 가장 나은 선택은 " + names(better) + copula(better) + "습니다."));
        } else if (fits.contains(hired)) {
            out.add("그런 사람은 " + names(fits) + copula(fits) + "고, "
                + (fits.size() == 1 ? "그 사람을" : "그중 " + hired.who().code() + "를") + " 뽑았습니다.");
        } else {
            out.add("그런 사람은 " + names(fits) + copula(fits) + "습니다. " + heard(fits));
        }
        String who = hired.who().code() + "는 ";
        if (sel.refused())
            out.add(who + "압박을 받다 무너져 입사를 거절했습니다.");
        else if (hired.wasBroken())
            out.add(who + "압박을 받다 무너진 채 입사해 안정 점수가 " + GameConfig.BROKEN_HIRE_PENALTY + "점 깎였습니다.");
        else if (hired.state() == ai.AttitudeState.ANGRY)
            out.add(who + "화가 난 채 입사해 안정 점수가 " + GameConfig.ANGRY_HIRE_PENALTY + "점 깎였습니다.");
        var legal = sel.legalReasons();
        if (!legal.isEmpty())
            out.add(hired.who().code() + "를 뽑은 뒤 법 문제(" + String.join(", ", legal) + ")가 생겨 안정 점수가 "
                + GameConfig.LEGAL_PENALTY + "점 깎였습니다.");
        return out;
    }

    /** 영어판 요약. 한국어판과 같은 경우를 같은 순서로 쓴다. */
    private static List<String> summaryEn(Selection sel) {
        Scenario sc = sel.scenario();
        var out = new ArrayList<String>();
        out.add("Who this job really needed: " + sc.realNeedText());
        var fits = sel.round().sessions().stream().filter(s -> s.who().truth().matches(sc.realNeed())).toList();
        var hired = sel.hired();
        if (fits.isEmpty()) {
            int best = sel.round().sessions().stream().mapToInt(s -> Selection.matchScore(s.who().truth(), sc)).max().orElse(0);
            var better = sel.rejected().stream().filter(s -> Selection.matchScore(s.who().truth(), sc) == best
                && best > Selection.matchScore(hired.who().truth(), sc)).toList();
            out.add("No one in this group was that person."
                + (better.isEmpty() ? " This was the best choice available."
                                    : (better.size() == 1 ? " The best choice was " : " The best choices were ") + names(better) + "."));
        } else if (fits.contains(hired)) {
            out.add((fits.size() == 1 ? "The person who fit was " : "The people who fit were ") + names(fits) + ", and you hired "
                + (fits.size() == 1 ? "them." : hired.who().code() + "."));
        } else {
            out.add((fits.size() == 1 ? "The person who fit was " : "The people who fit were ") + names(fits) + ". "
                + heardEn(fits));
        }
        String code = hired.who().code();
        if (sel.refused())
            out.add(code + " cracked under pressure and declined the offer.");
        else if (hired.wasBroken())
            out.add(code + " cracked under pressure and started the job that way, so stability dropped by "
                + GameConfig.BROKEN_HIRE_PENALTY + " points.");
        else if (hired.state() == ai.AttitudeState.ANGRY)
            out.add(code + " started the job still angry, so stability dropped by " + GameConfig.ANGRY_HIRE_PENALTY + " points.");
        var legal = sel.legalReasons();
        if (!legal.isEmpty())
            out.add("Hiring " + code + " led to legal trouble (" + String.join(", ", legal) + "), so stability dropped by "
                + GameConfig.LEGAL_PENALTY + " points.");
        return out;
    }

    private static String heardEn(List<InterviewSession> fits) {
        String codes = and(fits.stream().map(s -> s.who().code()).toList());
        if (fits.stream().anyMatch(s -> !known(s).isEmpty() || told(s)))
            return "You heard " + codes + " out and still hired someone else.";
        if (fits.stream().allMatch(s -> s.turnsUsed() <= 1)) return "You asked " + codes + " almost nothing in the interview.";
        return "You asked " + codes + " questions but never heard about that experience.";
    }

    /** "A", "A and C", "A, B and C". */
    private static String and(List<String> items) { return join(items, " and "); }

    private static String or(List<String> items) { return join(items, " or "); }

    private static String join(List<String> items, String last) {
        if (items.size() <= 1) return String.join("", items);
        return String.join(", ", items.subList(0, items.size() - 1)) + last + items.getLast();
    }

    /** 놓친 적임자에게서 무엇을 들었는지. 하나라도 들었으면 들은 쪽으로, 아니면 물은 만큼으로 쓴다. */
    private static String heard(List<InterviewSession> fits) {
        String codes = String.join("·", fits.stream().map(s -> s.who().code()).toList());
        if (fits.stream().anyMatch(s -> !known(s).isEmpty() || told(s)))
            return codes + "의 이야기를 듣고도 다른 사람을 뽑았습니다.";
        if (fits.stream().allMatch(s -> s.turnsUsed() <= 1)) return "면접에서 " + codes + "에게는 거의 묻지 않았습니다.";
        return codes + "에게 물었지만 그 경험은 듣지 못했습니다.";
    }

    private static String names(List<InterviewSession> list) {
        var each = list.stream().map(s -> s.who().code() + " " + s.who().name()).toList();
        return Lang.en() ? and(each) : String.join(", ", each);
    }

    /** "서은재였", "김민준이었". 여럿이면 마지막 이름 기준. */
    private static String copula(List<InterviewSession> list) {
        return EpilogueText.hasBatchim(list.getLast().who().name()) ? "이었" : "였";
    }

    /** 한 사람: 머리줄, 알게 된 것 / 모르고 지나간 것, 물었다면 들을 수 있었던 단어. */
    static List<String> person(InterviewSession s, Selection sel) {
        if (Lang.en()) return personEn(s, sel);
        var who = s.who();
        var out = new ArrayList<String>();
        String mark = s == sel.hired() ? (sel.refused() ? "  채용, 입사 거절" : "  채용") : "";
        out.add(who.code() + " " + who.name() + "  " + who.role().label() + mark);
        String quote = "\"" + who.truth().confessLine().strip() + "\"";
        var listed = listed(s);
        if (listed.isEmpty()) {
            // 이력서와 실제가 다르지 않은 사람: 그 사람의 사정 한 줄만.
            out.add("  이력서 그대로인 사람입니다.");
            out.add("  " + (told(s) ? KNOWN : UNKNOWN) + ": " + quote);
            return out;
        }
        var known = listed.stream().filter(s::revealed).toList();
        var unknown = listed.stream().filter(p -> !s.revealed(p)).toList();
        if (!known.isEmpty() || told(s)) {
            out.add("  " + KNOWN);
            for (Probe p : known) out.add("    " + line(p));
            if (told(s)) out.add("    " + quote);
        }
        if (!unknown.isEmpty() || !told(s)) {
            out.add("  " + UNKNOWN);
            for (Probe p : unknown) out.add("    " + line(p));
            if (!told(s)) out.add("    " + quote);
        }
        // 나이를 속인 미성년자의 나이 주장은 경험이 아니라 나이를 물어야 드러난다.
        Probe age = who.minor() ? who.truth().probes().getFirst() : null;
        if (age != null && unknown.contains(age)) out.add("  " + AGE_ASK);
        var words = askWords(unknown.stream().filter(p -> p != age).toList());
        if (!words.isEmpty())
            out.add("  " + String.join(", ", words.stream().map(w -> "'" + w + "'").toList())
                + "에 얽힌 경험을 물었다면 들을 수 있었습니다.");
        return out;
    }

    /** 영어판 한 사람. 구성은 person 과 같다. */
    private static List<String> personEn(InterviewSession s, Selection sel) {
        var who = s.who();
        var out = new ArrayList<String>();
        String mark = s == sel.hired() ? (sel.refused() ? "  hired, declined the offer" : "  hired") : "";
        out.add(who.code() + " " + who.name() + "  " + who.role().label() + mark);
        String quote = "\"" + who.truth().confessLine().strip() + "\"";
        var listed = listed(s);
        if (listed.isEmpty()) {
            out.add("  Exactly the person on the resume.");
            out.add("  " + (told(s) ? KNOWN_EN : UNKNOWN_EN) + ": " + quote);
            return out;
        }
        var known = listed.stream().filter(s::revealed).toList();
        var unknown = listed.stream().filter(p -> !s.revealed(p)).toList();
        if (!known.isEmpty() || told(s)) {
            out.add("  " + KNOWN_EN);
            for (Probe p : known) out.add("    " + lineEn(p));
            if (told(s)) out.add("    " + quote);
        }
        if (!unknown.isEmpty() || !told(s)) {
            out.add("  " + UNKNOWN_EN);
            for (Probe p : unknown) out.add("    " + lineEn(p));
            if (!told(s)) out.add("    " + quote);
        }
        Probe age = who.minor() ? who.truth().probes().getFirst() : null;
        if (age != null && unknown.contains(age)) out.add("  " + AGE_ASK_EN);
        var words = askWords(unknown.stream().filter(p -> p != age).toList());
        if (!words.isEmpty())
            out.add("  Asking about " + or(words.stream().map(w -> "'" + w + "'").toList())
                + " could have brought this out.");
        return out;
    }

    /** "이력서 주장: in fact, 실제 내용". 실제 내용이 "Actually"·"In fact"로 시작하면 그 말은 뗀다. */
    private static String lineEn(Probe p) {
        String truth = p.truth().strip().replaceAll("[.]+$", "")
            .replaceFirst("(?i)^(actually|in fact|in reality|really),? ", "");
        return p.claim().strip().replaceAll("[.]+$", "") + ": in fact, " + lowerFirst(truth);
    }

    /** 문장 첫머리의 대명사·관사·동사("She can…", "Worked…")는 쉼표 뒤로 이어지므로 소문자로. 이름 같은 고유 명사는 둔다. */
    static String lowerFirst(String s) {
        var m = java.util.regex.Pattern.compile("^([A-Z][a-z']*)\\b").matcher(s);
        if (!m.find()) return s;
        String w = m.group(1);
        boolean common = LOWER_FIRST.contains(w) || w.length() > 3 && w.endsWith("ed");
        return common ? Character.toLowerCase(s.charAt(0)) + s.substring(1) : s;
    }

    private static final java.util.Set<String> LOWER_FIRST = java.util.Set.of(
        "He", "She", "They", "It", "The", "A", "An", "His", "Her", "Their", "Has", "Had", "Was", "Is", "Can", "Could",
        "Only", "Never", "Once", "Still", "Just", "Already", "Spent", "Left", "Took", "Ran", "Got", "Quit", "Did", "Made");

    /** 실제 내용을 보일 주장: 이력서와 다른 주장, 그리고 숨은 적임자의 사실 주장(이력서보다 큰 실제). */
    static List<Probe> listed(InterviewSession s) {
        return s.who().truth().probes().stream().filter(p -> p.liar() || s.who().role() == Role.GEM).toList();
    }

    /** 면접에서 이 사람이 숨긴 사정을 직접 말했는가(스스로 털어놓았거나 무너지며 말했다). */
    static boolean told(InterviewSession s) { return s.baitConfessed() || s.wasBroken(); }

    static List<Probe> known(InterviewSession s) { return listed(s).stream().filter(s::revealed).toList(); }

    private static String line(Probe p) {
        String truth = p.truth().strip().replaceAll("[.]+$", "").replaceFirst("^실제(로는|로)? ", "");
        return p.claim().strip().replaceAll("[.]+$", "") + ": 실제로는 " + truth;
    }

    /** 질문 단어 표에 섞인 의문사·부사·지시어와, 어느 주장에나 붙는 막연한 말. 복기의 "물었다면" 문장에는 쓰지 않는다. */
    private static final List<String> NOT_TOPIC = List.of(
        "얼마나", "몇", "실제", "진짜", "정말", "언제", "어떻게", "왜", "누가", "무엇", "뭐", "빨리", "혹시", "처음", "다시",
        "오래", "어느", "무슨", "그저", "겨우", "그 ", "이 ", "저 ", "경력", "성격", "태도", "자기소개", "업무", "수행", "능력", "기술");
    /** 질문 단어가 조사나 활용 어미로 끝나면('화를', '싸운', '배우') 명사가 아니다. '묵묵히', '꼼꼼하게' 같은 부사도 뺀다. */
    private static final String NOT_NOUN_END = "을를는로운면우으나봤했한던된쳤두히함";
    /** 명사 뒤에 바로 붙을 수 있는 글자(조사). 이 밖의 한글이 붙어 나오면 어간('무서'워서, '지루'해서)으로 본다. */
    private static final String NOUN_NEXT = "은는이가을를에의로으와과도만랑께까부처마";

    /**
     * 물었다면 드러났을 단어: 주장마다 하나, 겹치지 않게 두 개까지.
     * 실제 내용에 나오는 명사 → 표에만 있는 명사 → 이력서 문구의 명사 순으로 고르고, 하나도 없으면 첫 주장의 문구를 쓴다.
     */
    public static List<String> askWords(List<Probe> unknown) {
        if (Lang.en()) return askWordsEn(unknown);
        var out = new LinkedHashSet<String>();
        for (Probe p : unknown) {
            if (out.size() >= 2) break;
            var words = p.triggerWords().stream().map(String::strip).toList();
            var topics = words.stream().filter(w -> topic(w, words) && noun(w, p.claim() + " " + p.truth()) && !out.contains(w))
                .toList();
            topics.stream().filter(w -> !p.claim().contains(w) && p.truth().contains(w)).findFirst()
                .or(() -> topics.stream().filter(w -> !p.claim().contains(w)).findFirst())
                .or(() -> topics.stream().findFirst())
                .ifPresent(out::add);
        }
        if (out.isEmpty() && !unknown.isEmpty()) out.add(unknown.getFirst().claim().strip());
        return List.copyOf(out);
    }

    /** 영어판에서 주제어로 쓰지 않는 말: 의문사·조동사·대명사와, 어느 주장에나 붙는 막연한 말. */
    private static final List<String> NOT_TOPIC_EN = List.of(
        "how", "what", "why", "when", "where", "who", "which", "whose", "did", "does", "do", "you", "your", "were", "was",
        "really", "actually", "exactly", "real", "true", "again", "first", "long", "many", "much", "ever", "the", "a", "an",
        "experience", "career", "job", "work", "skill", "skills", "ability", "personality", "attitude", "introduce",
        "yourself", "tell me", "about");

    /**
     * 영어판의 물었다면 드러났을 단어: 주장마다 하나, 겹치지 않게 두 개까지. 고르는 순서는 한국어판과 같다
     * (실제 내용에 나오는 말 → 주장 문구에 없는 말 → 아무 말). 의문사가 든 구절과 숫자는 뺀다.
     */
    private static List<String> askWordsEn(List<Probe> unknown) {
        var out = new LinkedHashSet<String>();
        for (Probe p : unknown) {
            if (out.size() >= 2) break;
            String claim = p.claim().toLowerCase(Locale.ROOT), truth = p.truth().toLowerCase(Locale.ROOT);
            var topics = p.triggerWords().stream().map(String::strip).filter(w -> topicEn(w) && !out.contains(w))
                .sorted(Comparator.comparing(InterviewerReview::verbLike)).toList();
            topics.stream().filter(w -> !Lang.has(claim, w) && Lang.has(truth, w)).findFirst()
                .or(() -> topics.stream().filter(w -> !Lang.has(claim, w)).findFirst())
                .or(() -> topics.stream().findFirst())
                .ifPresent(out::add);
        }
        if (out.isEmpty() && !unknown.isEmpty()) out.add(unknown.getFirst().claim().strip());
        return List.copyOf(out);
    }

    /** 동사·부사 꼴("installed", "handling", "quietly")은 명사보다 뒤로 미룬다. */
    private static boolean verbLike(String w) { return w.toLowerCase(Locale.ROOT).matches(".*[a-z](ed|ing|ly)$"); }

    /** 세 글자 이상, 숫자 없음, 구절의 낱말이 모두 의문사·막연한 말이 아니어야 하고 하나라도 들어 있으면 뺀다. */
    private static boolean topicEn(String w) {
        if (w.length() < 3 || w.matches(".*\\d.*")) return false;
        for (String part : w.toLowerCase(Locale.ROOT).split("[^a-z']+"))
            if (!part.isEmpty() && NOT_TOPIC_EN.contains(part)) return false;
        return !NOT_TOPIC_EN.contains(w.toLowerCase(Locale.ROOT));
    }

    /** 두 글자 이상, 숫자·의문사 없음, 명사로 끝남, 같은 주장의 다른 단어와 끝 글자만 다른 변형('화가'·'화를')이 아님. */
    private static boolean topic(String w, List<String> words) {
        if (w.length() < 2 || w.matches(".*\\d.*") || NOT_TOPIC.stream().anyMatch(w::contains)) return false;
        if (NOT_NOUN_END.indexOf(w.charAt(w.length() - 1)) >= 0 || w.endsWith("하게")) return false;
        String stem = w.substring(0, w.length() - 1);
        return words.stream().noneMatch(o -> !o.equals(w) && o.length() == w.length() && o.startsWith(stem));
    }

    /** 글 안에서 w 뒤에 조사·띄어쓰기·문장 부호만 오면 명사로 본다. 글에 없으면 명사로 둔다. */
    private static boolean noun(String w, String text) {
        for (int at = text.indexOf(w); at >= 0; at = text.indexOf(w, at + 1)) {
            int next = at + w.length();
            if (next >= text.length()) continue;
            char c = text.charAt(next);
            if (c >= '가' && c <= '힣' && NOUN_NEXT.indexOf(c) < 0) return false;
        }
        return true;
    }

    /** 위법 소지 질문과 해당 조항. 없으면 빈 목록. */
    static List<String> law(Selection sel) {
        if (Lang.en()) return lawEn(sel);
        var asks = new ArrayList<String>();
        boolean marriage = false;
        for (var s : sel.round().sessions())
            for (var a : s.illegalAsks()) {
                asks.add(s.who().code() + "에게 \"" + a.quote() + "\" (" + a.topic() + ")");
                marriage |= a.topic().equals(InterviewKnowledge.Restricted.MARRIAGE.label);
            }
        if (asks.isEmpty()) return List.of();
        var out = new ArrayList<String>();
        out.add("위법 소지 질문  " + InterviewKnowledge.LAW);
        out.add("  " + asks.getFirst() + (asks.size() > 1 ? " 외 " + (asks.size() - 1) + "건" : ""));
        for (String l : InterviewKnowledge.LAW_TEXT) out.add("  " + l);
        if (marriage) out.add("  " + InterviewKnowledge.MARRIAGE_NOTE);
        return out;
    }

    /**
     * 영어판: 법 조항 대신 "여러 나라에서 차별의 근거가 될 수 있는 질문"이라는 한 줄과 물은 말. 법 이름·과태료·결혼 관련 법 문장은 싣지 않는다.
     * 저장된 종류 이름이 한국어 이름이면 지금 언어의 이름으로 바꿔 쓰고, 이름이 없으면 괄호를 뺀다.
     */
    private static List<String> lawEn(Selection sel) {
        var asks = new ArrayList<String>();
        for (var s : sel.round().sessions())
            for (var a : s.illegalAsks()) {
                String topic = kindEn(a.topic());
                asks.add("To " + s.who().code() + ": \"" + a.quote() + "\"" + (topic == null ? "" : " (" + topic + ")"));
            }
        if (asks.isEmpty()) return List.of();
        var out = new ArrayList<String>();
        out.add(asks.size() == 1 ? "A question that can be grounds for discrimination in many countries"
                                 : "Questions that can be grounds for discrimination in many countries");
        out.add("  " + asks.getFirst() + (asks.size() > 1 ? ", and " + (asks.size() - 1) + " more" : ""));
        return out;
    }

    private static String kindEn(String topic) {
        if (topic == null || topic.isBlank()) return null;
        for (var r : InterviewKnowledge.Restricted.values())
            if (topic.equals(r.label) && r.label() != null) return r.label();
        return topic;
    }
}
