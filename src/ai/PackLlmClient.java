package ai;

import core.Grade;
import core.InterviewSession;
import core.Selection;
import data.AgeData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import model.Interviewee;
import model.Lang;
import model.Mix;
import model.NamePool;
import model.Probe;
import model.Role;
import model.Scenario;
import model.Story;

/**
 * 로컬 LLM 이 없을 때 미리 써 둔 지원자(Pack)로 면접을 보게 한다.
 * live 가 있으면(로컬 LLM 에 붙었으면) 모든 일을 live 에 맡기고, live 가 게임 중에 끊기면 다음 면접부터 묶음의 지원자를 앉힌다.
 * 판정은 여느 때처럼 Java 가 하고, 이 클래스는 Java 가 고른 지시와 초점에 맞는 대답을 묶음에서 꺼낸다.
 */
public final class PackLlmClient implements LlmClient {
    /** 언어별 묶음. 한국어 묶음과 영어 묶음은 사람·대사가 다르다. */
    private final Map<Lang, Pack> packs;
    private final LlmClient live;
    private final StubLlmClient stub = new StubLlmClient();
    /** 첫 면접에 한 번 띄울 안내. 타이틀에서 언어를 바꿀 수 있으므로 띄울 때의 언어로 만든다. */
    private volatile java.util.function.Supplier<String> notice;
    /** live 가 끊겨 묶음으로 넘어갔다는 안내를 이미 띄웠나. */
    private boolean switched;
    /** 이번 실행에서 앉힌 사람. 배경마다 다 돌 때까지 같은 사람을 다시 앉히지 않는다. */
    private final Map<String, Set<String>> seated = new HashMap<>();
    /** 지금 면접에 앉은 사람의 묶음. 열쇠는 배경과 이름. */
    private final Map<String, Pack.Entry> current = new HashMap<>();
    /** 면접마다 이미 꺼낸 줄. */
    private final Map<InterviewSession, Set<String>> used = Collections.synchronizedMap(new IdentityHashMap<>());

    /** live 가 null 이면 처음부터 묶음으로 돈다. notice 는 첫 면접에 한 번 띄울 안내. */
    public PackLlmClient(Pack pack, LlmClient live, String notice) {
        this(Map.of(Lang.KO, pack, Lang.EN, pack), live, notice);
    }

    /** 언어마다 묶음을 따로 준다. 빈 묶음인 언어는 live 나 기본 대사로 돈다. */
    public PackLlmClient(Map<Lang, Pack> packs, LlmClient live, String notice) {
        this(packs, live, notice == null || notice.isBlank() ? null : () -> notice);
    }

    /** 안내를 띄울 때의 언어로 만든다(LlmFinder.Found::notice). */
    public PackLlmClient(Map<Lang, Pack> packs, LlmClient live, java.util.function.Supplier<String> notice) {
        this.packs = Map.copyOf(packs);
        this.live = live;
        this.notice = notice;
    }

    public boolean hasLive() { return live != null; }

    /** 지금 언어의 묶음. */
    private Pack pack() { return packs.getOrDefault(Lang.now(), new Pack(List.of())); }

    // ---- 지원자 3인 ----

    @Override
    public synchronized Optional<List<Interviewee>> lineup(Scenario s, Random r) {
        if (live != null && live.writes()) return Optional.empty();
        if (live != null && !switched) {
            switched = true;
            notice = () -> Lang.t("로컬 LLM 연결이 끊겨 이번 면접부터 미리 써 둔 지원자로 진행합니다.",
                "Lost the connection to the local LLM. From this interview on, the pre-written applicants take over.");
        }
        var people = compose(s, Mix.pick(r), r);
        if (people.isEmpty()) people = compose(s, Mix.STANDARD, r);
        return people;
    }

    private Optional<List<Interviewee>> compose(Scenario s, Mix mix, Random r) {
        used.clear();
        var pack = pack();
        var seen = seated.computeIfAbsent(Lang.now().code + "/" + s.id(), k -> new HashSet<>());
        var chosen = new ArrayList<Pack.Entry>();
        for (Role role : mix.roles()) {
            var pool = new ArrayList<>(pack.of(s.id(), role));
            pool.removeAll(chosen);
            if (pool.isEmpty()) return Optional.empty();
            Collections.shuffle(pool, r);
            // 앞의 조건부터 지킨다: 겹치지 않는 이름과 성격, 눈에 띄는 나이·기괴 변주는 한 면접에 한 명, 아직 앉지 않은 사람.
            Pack.Entry pick = null;
            for (int level = 0; level < 4 && pick == null; level++) {
                for (var e : pool) {
                    if (fits(e, chosen, seen, level)) {
                        pick = e;
                        break;
                    }
                }
            }
            chosen.add(pick == null ? pool.getFirst() : pick);
        }
        if (chosen.stream().allMatch(e -> seen.contains(e.who().name()))) seen.clear();
        Collections.shuffle(chosen, r);
        var out = new ArrayList<Interviewee>();
        for (int i = 0; i < chosen.size(); i++) {
            var e = chosen.get(i);
            var w = e.who();
            seen.add(w.name());
            current.put(key(s.id(), w.name()), e);
            out.add(new Interviewee(String.valueOf((char) ('A' + i)), w.name(), w.age(), w.gender(), w.resume(), w.trait(),
                w.truth(), w.quirkOrNull(), w.role(), w.realAge()));
        }
        // 한 배경을 다 돌면 처음부터 다시 앉힌다.
        if (seen.size() >= pack.entries().stream().filter(e -> e.scenarioId().equals(s.id())).count()) seen.clear();
        return Optional.of(List.copyOf(out));
    }

    /** level 0 은 모든 조건, 1 은 이미 앉았던 사람도, 2 는 성격이 겹쳐도, 3 은 이름만 다르면. */
    private static boolean fits(Pack.Entry e, List<Pack.Entry> chosen, Set<String> seen, int level) {
        var w = e.who();
        String given = NamePool.given(w.name());
        if (chosen.stream().anyMatch(c -> NamePool.given(c.who().name()).equals(given))) return false;
        if (level >= 3) return true;
        if (level < 2 && chosen.stream().anyMatch(c -> c.who().trait().id().equals(w.trait().id()))) return false;
        if (notable(w) && chosen.stream().anyMatch(c -> notable(c.who()))) return false;
        if (w.quirkOrNull() != null && chosen.stream().anyMatch(c -> c.who().quirkOrNull() != null)) return false;
        return level >= 1 || !seen.contains(w.name());
    }

    private static boolean notable(Interviewee w) { return w.minor() || w.age() >= AgeData.ELDER_MIN; }

    private static String key(String scenarioId, String name) { return scenarioId + "/" + name; }

    private Pack.Entry entry(InterviewSession s) { return entry(s.scenario(), s.who()); }

    private Pack.Entry entry(Scenario s, Interviewee who) {
        return who.truth().packed() ? current.get(key(s.id(), who.name())) : null;
    }

    // ---- 대사 ----

    @Override
    public Optional<Reply> say(InterviewSession s, String playerLine, Directive d) {
        var e = entry(s);
        if (e == null) return live != null ? live.say(s, playerLine, d) : stub.say(s, playerLine, d);
        String line = line(e, s, playerLine, d);
        return line == null ? stub.say(s, playerLine, d) : Optional.of(new Reply(line, s.state()));
    }

    /** 지시와 초점에 맞는 줄. 같은 면접에서 이미 꺼낸 줄은 피하고, 다 썼으면 마지막 줄을 준다(면접이 '앞에서 말씀드린 그대로'로 바꾼다). */
    String line(Pack.Entry e, InterviewSession s, String playerLine, Directive d) {
        var spent = used.computeIfAbsent(s, k -> Collections.synchronizedSet(new HashSet<>()));
        if (InterviewSession.greeting().equals(playerLine)) return take(e.get(Pack.Key.GREET), spent, 0);
        Probe p = s.focus();
        int idx = p == null ? -1 : s.who().truth().probes().indexOf(p);
        switch (d) {
            case REVEAL, DODGE -> {
                if (idx >= 0 && !e.get(Pack.Key.claim(idx)).isEmpty()) {
                    int start = s.kind() == QuestionKind.FOLLOW_UP || s.timesProbed(p) >= 2 ? 1 : 0;
                    return take(e.get(Pack.Key.claim(idx)), spent, start);
                }
            }
            case CONFESS -> {
                var l = e.get(Pack.Key.CONFESS);
                return l.isEmpty() ? s.who().truth().confessLine() : take(l, spent, 0);
            }
            case AWKWARD -> {
                if (s.restricted() != null && !e.get(Pack.Key.awkward(s.restricted())).isEmpty())
                    return take(e.get(Pack.Key.awkward(s.restricted())), spent, 0);
                return null;
            }
            case HESITATE -> {
                // 머뭇거려도 급여·근무 시간처럼 자주 묻는 질문에는 그 대답을 한다. 긴장은 얼굴과 지문이 보여 준다.
                String old = eligibility(s.who(), playerLine);
                if (old != null) return old;
                String t = topicLine(e, playerLine, spent);
                return t != null ? t : orNull(take(e.get(Pack.Key.HESITATE), spent, 0));
            }
            case FALTER -> {
                return orNull(take(e.get(Pack.Key.FALTER), spent, 0));
            }
            case COUNTER -> {
                // 묶음의 반격 줄은 "거짓말 아니에요?"에 답한 것이다. 위법 소지 질문에는 기본 대사의 되묻는 줄을 쓴다.
                return s.restricted() != null ? null : orNull(take(e.get(Pack.Key.COUNTER), spent, 0));
            }
            default -> { }
        }
        String old = eligibility(s.who(), playerLine);
        if (old != null) return old;
        String t = topicLine(e, playerLine, spent);
        return t != null ? t : orNull(take(e.get(Pack.Key.NORMAL), spent, 0));
    }

    /** 영어판의 자격 확인("Are you 18 or older?", "Could I see some ID?")은 위법 소지 질문이 아니다. */
    private static final Pattern ADULT_ASK = Pattern.compile(
        "(?<!\\w)(18 or older|18 or over|over 18|older than 18|at least 18|18\\+|(of )?legal age|old enough|an adult)(?!\\w)",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern MINOR_ASK = Pattern.compile("(?<!\\w)(under 18|a minor|under-?age)(?!\\w)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ID_ASK = Pattern.compile(
        "\\b(see|show me|check) (your|some|an|a photo) (id|identification)\\b", Pattern.CASE_INSENSITIVE);

    /**
     * 묶음에는 성인이 자격 확인에 답한 줄이 없다. 성인은 Java가 나이로 짧게 답한다.
     * 미성년자는 "18"·"id" 가 나이 주장의 질문 단어라 그 주장을 캐묻는 것으로 받으므로 여기 오지 않는다.
     */
    public static String eligibility(Interviewee who, String playerLine) {
        if (!Lang.en() || who.minor() || playerLine == null) return null;
        if (MINOR_ASK.matcher(playerLine).find()) return "I'm " + who.age() + ".";
        if (ADULT_ASK.matcher(playerLine).find()) return "Yes. I'm " + who.age() + ".";
        if (ID_ASK.matcher(playerLine).find()) return "Sure. Here you go.";
        return null;
    }

    /** 자주 묻는 질문(Pack.Topic)의 대답. 이미 한 대답이면 null. */
    private static String topicLine(Pack.Entry e, String playerLine, Set<String> spent) {
        var topic = Pack.Topic.of(MoveClassifier.normalize(playerLine));
        if (topic.isEmpty()) return null;
        var l = e.get(Pack.Key.topic(topic.get()));
        return !l.isEmpty() && !spent.contains(l.getFirst()) ? take(l, spent, 0) : null;
    }

    private static String orNull(String s) { return s == null || s.isBlank() ? null : s; }

    /** start 번째부터 아직 안 꺼낸 줄. 다 꺼냈으면 마지막 줄. 줄이 없으면 null. */
    private static String take(List<String> lines, Set<String> spent, int start) {
        if (lines.isEmpty()) return null;
        for (int i = Math.min(start, lines.size() - 1); i < lines.size(); i++)
            if (spent.add(lines.get(i))) return lines.get(i);
        for (String l : lines) if (spent.add(l)) return l;
        return lines.getLast();
    }

    // ---- 90일 이야기 ----

    @Override
    public Optional<Story> story(Selection sel, StoryWriter.Plan plan) {
        var hired = sel.hired();
        var e = entry(hired);
        if (e == null) return live != null ? live.story(sel, plan) : Optional.empty();
        boolean revealed = revealed(hired);
        var hire = e.hires().stream().filter(h -> h.revealed() == revealed).findFirst()
            .or(() -> e.hires().stream().findFirst());
        if (hire.isEmpty()) return Optional.empty();
        var rejected = new ArrayList<List<String>>();
        for (var x : sel.rejected()) {
            var re = entry(x);
            if (re == null || re.elsewhere().size() != StoryWriter.ELSEWHERE_LINES) return Optional.empty();
            rejected.add(re.elsewhere());
        }
        var lines = new ArrayList<>(hire.get().lines());
        // 무너지거나 화난 채 들어온 사람의 첫 주. 위법 소지 질문 문의는 이야기 검사가 같은 자리에 넣는다.
        if (hired.illegalAsks().isEmpty() && !lines.isEmpty()) {
            if (hired.wasBroken()) lines.set(0, Lang.t("첫 주 내내 면접관과 마주치면 고개를 숙이고 지나갔습니다.",
                "All through the first week, kept their head down whenever they passed the interviewer."));
            else if (hired.everAngry()) lines.set(0, Lang.t("첫 주 내내 면접관에게는 꼭 필요한 말만 했습니다.",
                "All through the first week, said only what was strictly necessary to the interviewer."));
        }
        // 한 줄 평은 이 이야기를 쓸 때와 등급이 같을 때만 쓴다. 다르면 등급별 문장이 나간다.
        String comment = hire.get().grade().equals(sel.grade().name()) ? hire.get().comment() : "";
        var raw = new LinkedHashMap<String, Object>();
        raw.put("hire", lines);
        raw.put("rejected", rejected);
        raw.put("comment", comment);
        return StoryWriter.parse(Json.write(raw), plan);
    }

    /** 면접에서 주장을 확인했다고 볼 만한가: 거짓 주장 하나라도 드러났거나, 거짓 주장이 없으면 둘 이상 확인했다. */
    static boolean revealed(InterviewSession s) {
        var probes = s.who().truth().probes();
        if (probes.stream().anyMatch(p -> p.liar() && s.revealed(p))) return true;
        boolean liars = probes.stream().anyMatch(Probe::liar);
        return !liars && probes.stream().filter(s::revealed).count() >= 2;
    }

    // ---- 나머지는 live 에 ----

    @Override
    public Optional<String> comment(List<String> facts, Grade grade) {
        return live != null ? live.comment(facts, grade) : Optional.empty();
    }

    @Override
    public void warmUp() { if (live != null) live.warmUp(); }

    @Override
    public Optional<Interviewee> applicant(Scenario s, Interviewee skeleton, List<Interviewee> others) {
        return live != null ? live.applicant(s, skeleton, others) : Optional.empty();
    }

    @Override
    public boolean writes() { return live != null && live.writes(); }

    @Override
    public Optional<Story> story(StoryWriter.Plan plan) { return live != null ? live.story(plan) : Optional.empty(); }

    @Override
    public Optional<String> takeNotice() {
        var supplier = notice;
        String n = supplier == null ? null : supplier.get();
        if (n != null) {
            notice = () -> "";
            if (!n.isBlank()) return Optional.of(n);
        }
        return live != null ? live.takeNotice() : Optional.empty();
    }
}
