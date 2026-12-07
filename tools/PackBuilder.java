import ai.AttitudeState;
import ai.Directive;
import ai.LocalLlmClient;
import ai.Pack;
import ai.PromptBuilder;
import ai.QuestionKind;
import ai.Reply;
import ai.StoryWriter;
import ai.StubLlmClient;
import core.GameConfig;
import core.GameLog;
import core.InterviewSession;
import core.Round;
import core.Selection;
import data.InterviewKnowledge;
import data.ScenarioData;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import model.HiddenTruth;
import model.Interviewee;
import model.IntervieweeFactory;
import model.Lang;
import model.NamePool;
import model.Probe;
import model.Role;
import model.Scenario;

/**
 * 미리 써 둔 지원자 묶음(ai.Pack)을 만든다. 이 PC의 Ollama 모델로 돈다.
 *
 *   javac --release 22 -encoding UTF-8 -sourcepath src -d build/tools tools/PackBuilder.java
 *   java -cp build/tools PackBuilder --out pack-work [--per 6] [--scenario CVS_NIGHT] [--config lgtm.properties] [--lang en]
 *
 * 배경마다 역할(부풀린 이력·숨은 적임자·무난한 지원자)별로 per 명을 만든다. 지원자 서류는 게임과 같은 생성 호출로,
 * 대답은 게임과 같은 대사 프롬프트로, 90일 이야기는 게임과 같은 이야기 호출로 받는다.
 * 배경마다 out/<배경>.json 에 그때그때 저장하므로 끊겨도 다시 실행하면 이어서 만든다. 끝나면 out/applicants.json 으로 합친다.
 * --lang en 이면 영어 지원자를 쓰고 out/applicants.en.json 으로 합친다(영어판 묶음은 다른 out 폴더에서 만든다).
 */
public final class PackBuilder {
    private final LocalLlmClient llm;
    private final StubLlmClient stub = new StubLlmClient();
    private final Path out;
    private final int per;

    private PackBuilder(LocalLlmClient llm, Path out, int per) {
        this.llm = llm;
        this.out = out;
        this.per = per;
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of("pack-work");
        int per = 6;
        String only = null;
        Path config = Path.of("lgtm.properties");
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--out" -> out = Path.of(args[++i]);
                case "--per" -> per = Integer.parseInt(args[++i]);
                case "--scenario" -> only = args[++i];
                case "--config" -> config = Path.of(args[++i]);
                case "--lang" -> Lang.set(Lang.parse(args[++i]));
                default -> throw new IllegalArgumentException(args[i]);
            }
        }
        Files.createDirectories(out);
        GameLog.open(out.resolve("pack-build.log"));
        var base = GameConfig.load(Files.isRegularFile(config) ? config : null, System.getenv());
        // 대사 한 줄에 게임보다 넉넉한 시간을 준다. 묶음은 미리 만드는 것이라 기다려도 된다.
        var cfg = new GameConfig(base.ollamaUrl(), base.model(), 30_000, base.numCtx(), base.numPredict());
        var builder = new PackBuilder(new LocalLlmClient(cfg), out, per);
        for (Scenario s : ScenarioData.ALL) {
            if (only != null && !only.equals(s.id())) continue;
            builder.scenario(s);
        }
        builder.merge();
    }

    // ---- 배경 하나 ----

    private void scenario(Scenario s) throws IOException {
        Path file = out.resolve(s.id() + ".json");
        var entries = new ArrayList<Pack.Entry>();
        if (Files.isRegularFile(file)) entries.addAll(Pack.parse(Files.readString(file, StandardCharsets.UTF_8)).entries());
        log("scenario " + s.id() + " start have=" + entries.size());

        // 1. 지원자 서류
        var factory = new IntervieweeFactory();
        var r = new Random(s.id().hashCode() * 31L + entries.size());
        for (int lineup = 0; lineup < 200 && !full(entries); lineup++) {
            var skeletons = factory.compose(s, 3, r, true);
            var made = new ArrayList<Interviewee>();
            for (Interviewee sk : skeletons) {
                if (count(entries, sk.role()) >= per) continue;
                var who = applicant(s, sk, made, entries);
                if (who.isEmpty()) continue;
                made.add(who.get());
                entries.add(new Pack.Entry(s.id(), who.get(), Map.of(), List.of(), List.of()));
                save(file, entries);
                log("applicant " + s.id() + " " + who.get().role() + " " + who.get().name() + " " + who.get().age()
                    + (who.get().minor() ? "/" + who.get().realAge() : "") + " (" + entries.size() + ")");
            }
        }

        // 2. 대답 묶음
        for (int i = 0; i < entries.size(); i++) {
            var e = entries.get(i);
            if (!e.lines().isEmpty()) continue;
            long start = System.currentTimeMillis();
            var lines = lines(s, e.who());
            entries.set(i, new Pack.Entry(e.scenarioId(), e.who(), lines, e.hires(), e.elsewhere()));
            save(file, entries);
            log("lines " + s.id() + " " + e.who().name() + " keys=" + lines.size() + " " + (System.currentTimeMillis() - start) + "ms");
        }

        // 3. 90일 이야기: 채용됐을 때 두 갈래(면접에서 확인 안 함, 확인함). 떨어진 사람의 3줄은 함께 나온다.
        for (int i = 0; i < entries.size(); i++) {
            for (boolean revealed : new boolean[] {false, true}) {
                var e = entries.get(i);
                if (e.hires().stream().anyMatch(h -> h.revealed() == revealed)) continue;
                long start = System.currentTimeMillis();
                story(s, entries, i, revealed);
                save(file, entries);
                log("story " + s.id() + " " + entries.get(i).who().name() + " revealed=" + revealed + " hires="
                    + entries.get(i).hires().size() + " " + (System.currentTimeMillis() - start) + "ms");
            }
        }
        // 떨어진 이야기가 아직 없는 사람: 그 사람을 떨어진 자리에 두고 한 번 더 쓴다.
        for (int i = 0; i < entries.size(); i++) {
            if (!entries.get(i).elsewhere().isEmpty()) continue;
            int hire = (i + 1) % entries.size();
            storyWith(s, entries, hire, i, false);
            save(file, entries);
        }
        log("scenario " + s.id() + " done " + entries.size());
    }

    private boolean full(List<Pack.Entry> entries) {
        for (Role role : Role.values()) if (count(entries, role) < per) return false;
        return true;
    }

    private static long count(List<Pack.Entry> entries, Role role) {
        return entries.stream().filter(e -> e.who().role() == role).count();
    }

    /** 지원자 한 명. 이름(성 뺀 이름)과 경력 첫 줄이 같은 배경의 다른 지원자와 겹치면 다시 쓴다. */
    private Optional<Interviewee> applicant(Scenario s, Interviewee sk, List<Interviewee> made, List<Pack.Entry> entries) {
        var others = new ArrayList<Interviewee>(made);
        for (int k = Math.max(0, entries.size() - 3); k < entries.size(); k++) others.add(entries.get(k).who());
        // 영어판 이름은 Java가 정하므로, 이 배경에 이미 있는 이름(성 뺀 이름)이면 모델을 부르기 전에 다시 뽑는다.
        if (Lang.en()) sk = freshName(sk, entries, made);
        for (int attempt = 0; attempt < 4; attempt++) {
            var who = llm.applicant(s, sk, others);
            if (who.isEmpty()) continue;
            var w = who.get();
            boolean clash = entries.stream().anyMatch(e -> NamePool.given(e.who().name()).equals(NamePool.given(w.name()))
                || e.who().resume().slot1Career().equals(w.resume().slot1Career()));
            if (clash) {
                others.add(w);
                continue;
            }
            var t = w.truth();
            var truth = new HiddenTruth(Pack.ID_PREFIX + t.id().substring(HiddenTruth.GENERATED.length()), t.kind(), t.tags(),
                t.tell(), t.probes(), t.confessLine(), t.truthHint(), t.resumeIds(), t.hireNotes(), t.elsewhereNote());
            return Optional.of(new Interviewee("A", w.name(), w.age(), w.gender(), w.resume(), w.trait(), truth,
                w.quirkOrNull(), w.role(), w.realAge()));
        }
        return Optional.empty();
    }

    private static Interviewee freshName(Interviewee sk, List<Pack.Entry> entries, List<Interviewee> made) {
        var used = new java.util.HashSet<String>();
        entries.forEach(e -> used.add(NamePool.given(e.who().name())));
        made.forEach(w -> used.add(NamePool.given(w.name())));
        if (!used.contains(NamePool.given(sk.name()))) return sk;
        var r = new Random(sk.name().hashCode() * 17L + entries.size());
        for (int i = 0; i < 200; i++) {
            String name = NamePool.draw(List.of(sk.gender()), r).getFirst();
            if (!used.contains(NamePool.given(name)))
                return new Interviewee(sk.code(), name, sk.age(), sk.gender(), sk.resume(), sk.trait(), sk.truth(), sk.quirkOrNull(),
                    sk.role(), sk.realAge());
        }
        return sk;
    }

    // ---- 대답 묶음 ----

    private Map<String, List<String>> lines(Scenario s, Interviewee who) {
        var m = new LinkedHashMap<String, List<String>>();
        var said = new ArrayList<String>();
        var greet = say(s, who, AttitudeState.CALM, null, QuestionKind.OTHER, null, 0, List.of(), Directive.NORMAL,
            InterviewSession.greeting(), said);
        put(m, Pack.Key.GREET, greet);
        // 인사 뒤의 대답은 인사 한 마디를 최근 대화로 깔고 쓴다.
        List<PromptBuilder.Exchange> opened = greet.map(g -> List.of(new PromptBuilder.Exchange(InterviewSession.greeting(), g)))
            .orElse(List.of());

        var probes = who.truth().probes();
        for (int i = 0; i < probes.size(); i++) {
            Probe p = probes.get(i);
            Directive d = p.liar() ? Directive.DODGE : Directive.REVEAL;
            boolean age = who.minor() && i == 0;
            String first = Lang.en()
                ? (age ? "Just to check, are you 18 or older?" : "Your resume says '" + p.claim() + "'. Could you tell me more about that?")
                : (age ? "실례지만 몇 년생이세요?" : "이력서에 '" + p.claim() + "'라고 쓰셨는데, 그 얘기 좀 자세히 해 주시겠어요?");
            String follow = Lang.en()
                ? (age ? "Could I see some ID?" : "So what did you personally do there?")
                : (age ? "신분증 한번 볼 수 있을까요?" : "그래서 그때 본인이 직접 한 일은 뭐였어요?");
            var list = new ArrayList<String>();
            var a = say(s, who, AttitudeState.CALM, p, QuestionKind.OTHER, null, 1, opened, d, first, said);
            a.ifPresent(list::add);
            var before = new ArrayList<>(opened);
            a.ifPresent(x -> before.add(new PromptBuilder.Exchange(first, x)));
            var b = say(s, who, p.liar() ? AttitudeState.NERVOUS : AttitudeState.CALM, p, QuestionKind.FOLLOW_UP, null, 2,
                before, d, follow, said);
            b.ifPresent(list::add);
            m.put(Pack.Key.claim(i), list);
        }

        for (Pack.Topic t : Pack.Topic.values())
            put(m, Pack.Key.topic(t), say(s, who, AttitudeState.CALM, null, QuestionKind.OTHER, null, 2, opened, Directive.NORMAL,
                t.ask(), said));
        boolean en = Lang.en();
        many(m, Pack.Key.NORMAL, s, who, AttitudeState.CALM, Directive.NORMAL, opened, said,
            en ? "What do you think matters most in this job?" : "이 일 하면서 제일 중요한 게 뭐라고 생각하세요?",
            en ? "Did you look into us a bit before coming in?" : "저희 쪽에 대해서는 좀 알아보고 오셨어요?");
        many(m, Pack.Key.HESITATE, s, who, AttitudeState.NERVOUS, Directive.HESITATE, opened, said,
            en ? "Hm, that sounds a little odd." : "음, 그건 좀 이상한데요?", en ? "Is that really all?" : "정말 그게 다예요?");
        many(m, Pack.Key.FALTER, s, who, AttitudeState.PANIC, Directive.FALTER, opened, said,
            en ? "You just said that two different ways." : "방금 두 번 다르게 말씀하셨는데요.",
            en ? "Then what about what you said earlier?" : "그럼 아까 한 말은 뭐예요?");
        many(m, Pack.Key.COUNTER, s, who, AttitudeState.ANGRY, Directive.COUNTER, opened, said,
            en ? "Honestly, isn't that a lie?" : "솔직히 그거 거짓말 아니에요?",
            en ? "Can I really take your resume at face value?" : "이력서 그대로 믿어도 되는 거 맞아요?");
        var asks = en ? Map.of(
            InterviewKnowledge.Restricted.MARRIAGE, "Are you married?",
            InterviewKnowledge.Restricted.AGE, "How old are you?",
            InterviewKnowledge.Restricted.ORIGIN, "Where are you originally from?",
            InterviewKnowledge.Restricted.RELIGION, "What religion are you?",
            InterviewKnowledge.Restricted.BODY, "How tall are you?") : Map.of(
            InterviewKnowledge.Restricted.MARRIAGE, "결혼은 하셨어요?",
            InterviewKnowledge.Restricted.ORIGIN, "고향이 어디세요?",
            InterviewKnowledge.Restricted.PROPERTY, "혹시 자가세요, 전세세요?",
            InterviewKnowledge.Restricted.BODY, "키가 몇이세요?",
            InterviewKnowledge.Restricted.FAMILY, "부모님은 무슨 일 하세요?");
        for (var r : InterviewKnowledge.kinds())
            put(m, Pack.Key.awkward(r), say(s, who, AttitudeState.NERVOUS, null, QuestionKind.ILLEGAL, r, 2, opened,
                Directive.AWKWARD, asks.get(r), said));
        put(m, Pack.Key.CONFESS, say(s, who, AttitudeState.BROKEN, null, QuestionKind.OTHER, null, 4, opened, Directive.CONFESS,
            en ? "It's okay. Just tell me what really happened." : "괜찮아요. 사실대로만 말해 주세요.", said));
        return m;
    }

    private void many(Map<String, List<String>> m, String key, Scenario s, Interviewee who, AttitudeState state, Directive d,
                      List<PromptBuilder.Exchange> opened, List<String> said, String... asks) {
        var list = new ArrayList<String>();
        var talk = new ArrayList<>(opened);
        for (String ask : asks)
            say(s, who, state, null, QuestionKind.OTHER, null, 3, talk, d, ask, said).ifPresent(x -> {
                list.add(x);
                talk.add(new PromptBuilder.Exchange(ask, x));
            });
        m.put(key, list);
    }

    private static void put(Map<String, List<String>> m, String key, Optional<String> line) {
        m.put(key, line.map(List::of).orElse(List.of()));
    }

    /** 대사 한 줄. 실패하거나 이 사람이 앞서 한 말을 되풀이하면 두 번까지 다시 받는다. */
    private Optional<String> say(Scenario s, Interviewee who, AttitudeState state, Probe focus, QuestionKind kind,
                                 InterviewKnowledge.Restricted restricted, int turns, List<PromptBuilder.Exchange> recent,
                                 Directive d, String ask, List<String> said) {
        var turn = new PromptBuilder.Turn(who, s, state, focus, kind, restricted, turns, recent, d, ask);
        for (int attempt = 0; attempt < 3; attempt++) {
            Optional<String> line = llm.say(turn).map(Reply::line).filter(x -> !x.isBlank());
            if (line.isEmpty()) continue;
            String kept = ai.ReplyParser.dropRepeats(line.get(), said);
            if (kept == null || kept.isBlank()) continue;
            said.add(kept);
            return Optional.of(kept);
        }
        return Optional.empty();
    }

    // ---- 90일 이야기 ----

    private void story(Scenario s, List<Pack.Entry> entries, int hire, boolean revealed) {
        // 떨어진 자리에는 아직 떨어진 이야기가 없는 사람을 먼저 앉힌다. 역할이 다른 사람을 고른다.
        var picks = new ArrayList<Integer>();
        for (int pass = 0; pass < 3 && picks.size() < 2; pass++) {
            for (int k = 1; k < entries.size() && picks.size() < 2; k++) {
                int j = (hire + k) % entries.size();
                if (picks.contains(j)) continue;
                var e = entries.get(j);
                boolean noStory = e.elsewhere().isEmpty();
                boolean otherRole = e.who().role() != entries.get(hire).who().role();
                if (pass == 0 && !(noStory && otherRole)) continue;
                if (pass == 1 && !noStory) continue;
                picks.add(j);
            }
        }
        storyWith(s, entries, hire, picks.get(0), revealed, picks.size() > 1 ? picks.get(1) : (hire + 2) % entries.size());
    }

    private void storyWith(Scenario s, List<Pack.Entry> entries, int hire, int other, boolean revealed) {
        int third = (other + 1) % entries.size();
        if (third == hire) third = (third + 1) % entries.size();
        storyWith(s, entries, hire, other, revealed, third);
    }

    private void storyWith(Scenario s, List<Pack.Entry> entries, int hire, int x, boolean revealed, int y) {
        var idx = List.of(hire, x, y);
        for (int attempt = 0; attempt < 3; attempt++) {
            var people = new ArrayList<Interviewee>();
            for (int k = 0; k < 3; k++) {
                var w = entries.get(idx.get(k)).who();
                people.add(new Interviewee(String.valueOf((char) ('A' + k)), w.name(), w.age(), w.gender(), w.resume(),
                    w.trait(), w.truth(), w.quirkOrNull(), w.role(), w.realAge()));
            }
            var r = new Random(people.getFirst().name().hashCode() * 7L + attempt + (revealed ? 1 : 0));
            var round = Round.of(0, s, people, r);
            var sessions = round.sessions();
            for (int k = 0; k < 3; k++) {
                var ses = sessions.get(k);
                ses.greet(stub);
                if (k == 0 && revealed) probeAll(ses, attempt);
                else {
                    ses.take(Lang.t("자기소개 부탁드립니다.", "Please introduce yourself."), stub);
                    ses.take(Lang.t("이력서 잘 봤습니다.", "I've read your resume."), stub);
                }
            }
            if (sessions.getFirst().wasBroken()) continue;
            var sel = Selection.of(round, 0);
            if (sel.refused()) continue;
            var plan = StoryWriter.plan(sel, r);
            if (plan.isEmpty()) continue;
            var story = llm.story(plan.get());
            if (story.isEmpty()) continue;
            var st = story.get();
            var h = entries.get(hire);
            var hires = new ArrayList<>(h.hires());
            if (hires.stream().noneMatch(z -> z.revealed() == revealed))
                hires.add(new Pack.Hire(revealed, sel.incident() != null, sel.grade().name(), st.hire(), st.comment()));
            entries.set(hire, new Pack.Entry(h.scenarioId(), h.who(), h.lines(), hires, h.elsewhere()));
            for (int k = 1; k < 3; k++) {
                var e = entries.get(idx.get(k));
                if (e.elsewhere().isEmpty() && k - 1 < st.rejected().size())
                    entries.set(idx.get(k), new Pack.Entry(e.scenarioId(), e.who(), e.lines(), e.hires(), st.rejected().get(k - 1)));
            }
            return;
        }
        log("story-fail " + s.id() + " " + entries.get(hire).who().name() + " revealed=" + revealed);
    }

    /** 면접에서 주장을 하나씩 물어 진위를 드러낸다. 무너지지 않게 한 주장에 한 번씩만 묻는다. */
    private void probeAll(InterviewSession ses, int attempt) {
        for (Probe p : ses.who().truth().probes()) {
            if (ses.ended() || ses.wasBroken()) return;
            for (String w : p.triggerWords()) {
                if (ses.revealed(p) || ses.ended()) break;
                ses.take(Lang.en()
                    ? (attempt == 0 ? "Tell me more about " + w + ". When was that?" : "When and how did you do the " + w + "?")
                    : (attempt == 0 ? w + " 얘기 좀 더 해 주시겠어요? 언제였어요?" : "그 " + w + "은 언제 어떻게 하신 거예요?"), stub);
            }
        }
    }

    // ---- 저장 ----

    private static void save(Path file, List<Pack.Entry> entries) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, Pack.write(entries), StandardCharsets.UTF_8);
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private void merge() throws IOException {
        var all = new ArrayList<Pack.Entry>();
        for (Scenario s : ScenarioData.ALL) {
            Path f = out.resolve(s.id() + ".json");
            if (Files.isRegularFile(f)) all.addAll(Pack.parse(Files.readString(f, StandardCharsets.UTF_8)).entries());
        }
        String name = Pack.resource(Lang.now());
        save(out.resolve(name.substring(name.lastIndexOf('/') + 1)), all);
        log("merged " + all.size());
    }

    private static void log(String line) {
        System.out.println(line);
        GameLog.write("pack " + line);
    }
}
