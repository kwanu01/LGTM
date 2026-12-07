package ai;

import data.InterviewKnowledge;
import data.QuirkData;
import data.TraitData;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import model.Gender;
import model.HiddenTruth;
import model.Interviewee;
import model.Lang;
import model.Probe;
import model.Resume;
import model.Role;
import model.TruthKind;

/**
 * 미리 써 둔 지원자 묶음. 로컬 LLM이 없을 때 이 지원자들이 면접을 본다.
 * 지원자마다 서류(모델이 쓴 지원자 그대로), 대답 묶음, 90일 이야기를 갖는다.
 * 대답 묶음은 게임과 같은 대사 프롬프트(PromptBuilder)로 미리 받아 둔 것이다. 게임 중에는 Java가 고른 지시와 초점에 맞는 줄을 꺼낸다.
 * 묶음은 tools/PackBuilder 가 이 PC의 모델로 만들고, jar 안의 pack/applicants.json 으로 들어간다.
 */
public final class Pack {
    public static final String RESOURCE = "/pack/applicants.json";
    /** 영어판 묶음. 영어 지원자는 영어 표(성격·변주)와 영어 대사로 쓴다. */
    public static final String RESOURCE_EN = "/pack/applicants.en.json";

    public static String resource(Lang lang) { return lang == Lang.EN ? RESOURCE_EN : RESOURCE; }
    /** 미리 쓴 지원자의 진실 id 앞머리. "GEN_"으로 시작하므로 생성 지원자의 규칙(보고서 문장, 미성년자 판별 등)을 그대로 따른다. */
    public static final String ID_PREFIX = HiddenTruth.GENERATED + "PACK_";

    /**
     * 채용됐을 때의 90일 이야기 한 갈래. revealed 는 면접에서 주장을 확인했다고 놓고 쓴 이야기인지,
     * incident 는 일터 사건이 들어간 이야기인지(등급의 법 문제와 맞춘다), grade 는 쓸 때의 등급(한 줄 평은 등급이 같을 때만 쓴다).
     */
    public record Hire(boolean revealed, boolean incident, String grade, List<String> lines, String comment) {
        public Hire {
            lines = List.copyOf(lines);
            comment = comment == null ? "" : comment;
        }
    }

    /** 지원자 한 명. lines 의 열쇠는 Key 를 본다. elsewhere 는 떨어졌을 때의 3줄(없으면 비어 있다). */
    public record Entry(String scenarioId, Interviewee who, Map<String, List<String>> lines, List<Hire> hires,
                        List<String> elsewhere) {
        public Entry {
            var copy = new LinkedHashMap<String, List<String>>();
            lines.forEach((k, v) -> copy.put(k, List.copyOf(v)));
            lines = java.util.Collections.unmodifiableMap(copy);
            hires = List.copyOf(hires);
            elsewhere = List.copyOf(elsewhere);
        }

        public List<String> get(String key) { return lines.getOrDefault(key, List.of()); }
    }

    /** 대답 묶음의 열쇠. */
    public static final class Key {
        private Key() {}
        public static final String GREET = "greet", NORMAL = "normal", HESITATE = "hesitate", FALTER = "falter",
            COUNTER = "counter", CONFESS = "confess";
        /** i 번째 주장에 대한 대답. [첫 질문, 꼬리질문] 순서. */
        public static String claim(int i) { return "claim" + i; }
        public static String topic(Topic t) { return "normal." + t.name(); }
        public static String awkward(InterviewKnowledge.Restricted r) { return "awkward." + r.name(); }
    }

    /**
     * 면접에서 자주 나오는, 이력서 주장과 상관없는 질문. 대답 묶음에 질문마다 한 줄씩 있고,
     * 게임 중에는 면접관의 말에 이 낱말이 있으면 그 줄을 꺼낸다. 앞에 있는 것이 먼저다(그만둔 '이유'가 지원 '이유'보다 먼저).
     */
    public enum Topic {
        QUIT("그만[두뒀]|퇴사|이직|관[두뒀]|나오신 이유|나온 이유|떠나", "전에 하던 일은 왜 그만두셨어요?",
            "\\b(?:quit|leave|left|leaving|resign\\w*|moving on|move on)\\b", "Why did you leave your last job?"),
        PAY("급여|시급|연봉|월급|페이|보수|돈은|돈을|희망 ?금액", "급여는 어느 정도 생각하세요?",
            "\\b(?:pay|salary|wages?|hourly rate|compensation|expect(?:ed|ing)? to (?:make|earn)|how much)\\b",
            "What kind of pay are you looking for?"),
        SCHEDULE("야간|주말|근무 ?시간|언제부터|출근|교대|몇 시|밤에|새벽", "근무 시간은 괜찮으세요? 언제부터 나올 수 있어요?",
            "\\b(?:nights?|weekends?|hours|shifts?|schedule|start date|when can you start|overnight|early mornings?)\\b",
            "Are the hours okay for you? When could you start?"),
        STRENGTH("장점|강점|잘하는|자신 ?있", "본인 장점이 뭐라고 생각하세요?",
            "\\b(?:strengths?|good at|best at|confident)\\b", "What would you say your strengths are?"),
        WEAKNESS("단점|약점|부족한|못하는", "단점은 뭐라고 생각하세요?",
            "\\b(?:weakness\\w*|weak spots?|not good at|struggle with)\\b", "And your weaknesses?"),
        SELF("자기소개|자기 소개|소개해|소개 좀|어떤 사람", "간단하게 자기소개 부탁드립니다.",
            "\\b(?:introduce yourself|tell me about yourself|about yourself|who you are)\\b",
            "Could you briefly introduce yourself?"),
        MOTIVE("지원|동기|왜 (이|여기|저희|우리)", "여기는 왜 지원하셨어요?",
            "\\b(?:why (?:did you )?appl\\w*|why (?:this|here|us)|why do you want|what brings you|motivat\\w*)\\b",
            "Why did you apply here?"),
        LAST("마지막|하고 싶은 말|질문 있|궁금한", "마지막으로 하고 싶은 말 있으세요?",
            "\\b(?:anything (?:else|to add)|any questions|last thing|final words?|before we wrap up)\\b",
            "Is there anything else you'd like to say?");

        final Lang.Rx words;
        private final String ask, askEn;

        Topic(String words, String ask, String wordsEn, String askEn) {
            this.words = Lang.pattern(Pattern.compile(words), Pattern.compile(wordsEn, Pattern.CASE_INSENSITIVE));
            this.ask = ask;
            this.askEn = askEn;
        }

        /** 대답 묶음을 만들 때 면접관이 하는 말(지금 언어). */
        public String ask() { return Lang.t(ask, askEn); }

        public static Optional<Topic> of(String text) {
            for (Topic t : values()) if (t.words.matcher(text).find()) return Optional.of(t);
            return Optional.empty();
        }
    }

    private final List<Entry> entries;

    public Pack(List<Entry> entries) { this.entries = List.copyOf(entries); }

    public List<Entry> entries() { return entries; }
    public boolean isEmpty() { return entries.isEmpty(); }

    public List<Entry> of(String scenarioId, Role role) {
        return entries.stream().filter(e -> e.scenarioId().equals(scenarioId) && e.who().role() == role).toList();
    }

    /** jar 안의 지금 언어 묶음. */
    public static Pack load() { return load(Lang.now()); }

    /** jar 안의 그 언어 묶음. 없거나 읽지 못하면 빈 묶음. */
    public static Pack load(Lang lang) {
        try (InputStream in = Pack.class.getResourceAsStream(resource(lang))) {
            if (in == null) return new Pack(List.of());
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), lang);
        } catch (IOException | RuntimeException e) {
            core.GameLog.write("pack-load-fail " + e);
            return new Pack(List.of());
        }
    }

    // ---- JSON ----

    public static Pack parse(String json) throws IOException { return parse(json, Lang.now()); }

    /** 그 언어의 표(성격·변주)로 읽는다. */
    public static Pack parse(String json, Lang lang) throws IOException {
        var root = Json.object(json);
        var out = new ArrayList<Entry>();
        if (root.get("applicants") instanceof List<?> list)
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> m)) continue;
                // 표에서 빠진 성격·변주로 쓴 사람은 건너뛴다. 나머지는 그대로 쓴다.
                try {
                    out.add(entry(m, lang));
                } catch (IllegalArgumentException e) {
                    core.GameLog.write("pack-skip " + e.getMessage());
                }
            }
        return new Pack(out);
    }

    public static String write(List<Entry> entries) {
        var list = new ArrayList<Object>();
        for (Entry e : entries) list.add(map(e));
        var root = new LinkedHashMap<String, Object>();
        root.put("version", 1);
        root.put("applicants", list);
        return Json.write(root);
    }

    public static Map<String, Object> map(Entry e) {
        var who = e.who();
        var t = who.truth();
        var m = new LinkedHashMap<String, Object>();
        m.put("scenario", e.scenarioId());
        m.put("name", who.name());
        m.put("age", who.age());
        m.put("realAge", who.realAge());
        m.put("gender", who.gender().name());
        m.put("role", who.role().name());
        m.put("trait", who.trait().id());
        m.put("quirk", who.quirkOrNull() == null ? null : who.quirkOrNull().id());
        m.put("resume", who.resume().lines());
        var truth = new LinkedHashMap<String, Object>();
        truth.put("id", t.id());
        truth.put("kind", t.kind().name());
        truth.put("tags", t.tags().stream().sorted().toList());
        truth.put("tell", t.tell());
        var probes = new ArrayList<Object>();
        for (Probe p : t.probes()) {
            var pm = new LinkedHashMap<String, Object>();
            pm.put("claim", p.claim());
            pm.put("truth", p.truth());
            pm.put("liar", p.liar());
            pm.put("triggers", p.triggerWords());
            pm.put("tag", p.tagLabel());
            probes.add(pm);
        }
        truth.put("probes", probes);
        truth.put("confess", t.confessLine());
        truth.put("hint", t.truthHint());
        truth.put("hireNotes", t.hireNotes());
        truth.put("elsewhereNote", t.elsewhereNote());
        m.put("truth", truth);
        m.put("lines", e.lines());
        var hires = new ArrayList<Object>();
        for (Hire h : e.hires()) {
            var hm = new LinkedHashMap<String, Object>();
            hm.put("revealed", h.revealed());
            hm.put("incident", h.incident());
            hm.put("grade", h.grade());
            hm.put("lines", h.lines());
            hm.put("comment", h.comment());
            hires.add(hm);
        }
        m.put("hires", hires);
        m.put("elsewhere", e.elsewhere());
        return m;
    }

    public static Entry entry(Map<?, ?> m) throws IOException { return entry(m, Lang.now()); }

    public static Entry entry(Map<?, ?> m, Lang lang) throws IOException {
        String scenario = str(m, "scenario");
        int age = num(m, "age"), realAge = num(m, "realAge");
        var gender = Gender.valueOf(str(m, "gender"));
        var role = Role.valueOf(str(m, "role"));
        var trait = TraitData.byId(str(m, "trait"), lang);
        var quirk = m.get("quirk") instanceof String q ? QuirkData.byId(q, lang) : null;
        var r = strings(m.get("resume"));
        if (r.size() != 3) throw new IOException("이력서 줄 수");
        var resume = new Resume("GEN", r.get(0), r.get(1), r.get(2), age, age);
        if (!(m.get("truth") instanceof Map<?, ?> t)) throw new IOException("진실 없음");
        var probes = new ArrayList<Probe>();
        if (t.get("probes") instanceof List<?> ps)
            for (Object o : ps)
                if (o instanceof Map<?, ?> p)
                    probes.add(new Probe(str(p, "claim"), str(p, "truth"), Boolean.TRUE.equals(p.get("liar")),
                        strings(p.get("triggers")), str(p, "tag")));
        var truth = new HiddenTruth(str(t, "id"), TruthKind.valueOf(str(t, "kind")), new HashSet<>(strings(t.get("tags"))),
            str(t, "tell"), probes, str(t, "confess"), str(t, "hint"), List.of(), strings(t.get("hireNotes")),
            t.get("elsewhereNote") instanceof String s ? s : "");
        var who = new Interviewee("A", str(m, "name"), age, gender, resume, trait, truth, quirk, role, realAge);
        var lines = new LinkedHashMap<String, List<String>>();
        if (m.get("lines") instanceof Map<?, ?> lm)
            for (var en : lm.entrySet()) lines.put(String.valueOf(en.getKey()), strings(en.getValue()));
        var hires = new ArrayList<Hire>();
        if (m.get("hires") instanceof List<?> hs)
            for (Object o : hs)
                if (o instanceof Map<?, ?> h)
                    hires.add(new Hire(Boolean.TRUE.equals(h.get("revealed")), Boolean.TRUE.equals(h.get("incident")),
                        str(h, "grade"), strings(h.get("lines")), h.get("comment") instanceof String c ? c : ""));
        return new Entry(scenario, who, lines, hires, strings(m.get("elsewhere")));
    }

    private static String str(Map<?, ?> m, String key) throws IOException {
        if (m.get(key) instanceof String s) return s;
        throw new IOException(key + " 없음");
    }

    private static int num(Map<?, ?> m, String key) throws IOException {
        if (m.get(key) instanceof BigDecimal n) return n.intValue();
        if (m.get(key) instanceof Number n) return n.intValue();
        throw new IOException(key + " 없음");
    }

    private static List<String> strings(Object o) {
        var out = new ArrayList<String>();
        if (o instanceof List<?> l) for (Object x : l) if (x instanceof String s) out.add(s);
        return out;
    }
}
