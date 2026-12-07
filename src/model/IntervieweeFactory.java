package model;

import core.GameConfig;
import data.AgeData;
import data.QuirkData;
import data.ResumeData;
import data.TraitData;
import data.TruthData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 한 라운드의 지원자 3인을 만든다 (문서 02 §6).
 * 역할 구성은 Mix 가 정한다(기본은 부풀린 이력·숨은 적임자·무난한 지원자 한 명씩). 숨은 적임자는 realNeed 와 태그가 맞고,
 * 부풀린 이력의 결함은 이력서에서 손잡이(trigger 단어)를 내준다. 성격은 역할과 상관없이 13종에서 서로 다르게 뽑는다.
 */
public final class IntervieweeFactory {
    /** null 이 아니면 역할 구성을 이것으로 고정한다(검사용). */
    private final Mix fixed;
    /** null 이면 판마다 확률로 정하고, 아니면 이것으로 고정한다(검사용). */
    private final AgeTwist twist;

    public IntervieweeFactory() { this(null, null); }

    /** 역할 구성을 고정한 검사용. 눈에 띄는 나이는 붙이지 않는다. */
    public IntervieweeFactory(Mix fixed) { this(fixed, AgeTwist.NONE); }

    public IntervieweeFactory(Mix fixed, AgeTwist twist) {
        this.fixed = fixed;
        this.twist = twist;
    }

    /** 표만으로 3인을 만든다(모델이 다시 쓰지 않는다). 이력서가 겹치는 구성이면 기본 구성으로 바꾼다. */
    public List<Interviewee> compose(Scenario s, int roundNo, Random r) {
        return compose(s, roundNo, r, false);
    }

    /**
     * rewritten 이면 모델이 내용을 새로 쓰므로 같은 진실·이력서를 두 자리에 써도 된다(진실 표가 적은 배경의 숨은 적임자 둘 등).
     * 아니면 이력서가 겹치지 않는 구성만 쓰고, 안 되면 기본 구성으로 바꾼다.
     */
    public List<Interviewee> compose(Scenario s, int roundNo, Random r, boolean rewritten) {
        Mix mix = fixed != null ? fixed : Mix.pick(r);
        var slots = slots(s, mix, r, rewritten);
        if (slots == null) slots = slots(s, Mix.STANDARD, r, true);

        // 성격: 역할과 상관없이 13종에서 서로 다르게.
        var traits = new ArrayList<>(TraitData.ALL);
        Collections.shuffle(traits, r);

        // 기괴 변주: 라운드당 최대 1명, 부풀린 이력이 아닌 사람.
        var quirks = new Quirk[slots.size()];
        if (r.nextDouble() < GameConfig.quirkChance(roundNo, s.tone())) {
            var open = new ArrayList<Integer>();
            for (int i = 0; i < slots.size(); i++) if (slots.get(i).role() != Role.TRAP) open.add(i);
            if (!open.isEmpty()) {
                int i = open.get(r.nextInt(open.size()));
                quirks[i] = pickQuirk(s.tone(), traits.get(i), slots.get(i).truth(), r);
            }
        }

        // 성별, 이름, 입장 순서.
        var genders = new ArrayList<Gender>();
        for (int i = 0; i < 3; i++) genders.add(r.nextBoolean() ? Gender.MALE : Gender.FEMALE);
        var names = NamePool.draw(genders, r);
        var order = new ArrayList<>(List.of(0, 1, 2));
        Collections.shuffle(order, r);
        var out = new ArrayList<Interviewee>();
        for (int i = 0; i < 3; i++) {
            int k = order.get(i);
            var slot = slots.get(k);
            String code = String.valueOf((char) ('A' + i));
            out.add(new Interviewee(code, names.get(i), age(slot.resume(), r), genders.get(i), slot.resume(), traits.get(k),
                slot.truth(), quirks[k], slot.role()));
        }
        ageTwist(s, out, r, rewritten);
        return List.copyOf(out);
    }

    /**
     * 나이가 눈에 띄는 자리 하나. 위의 뽑기를 마친 뒤에 정하므로 나머지 조합은 그대로다.
     * 미성년자: 부풀린 이력 한 사람을 표의 미성년자(이력서 20세, 실제 17세)로 바꾼다. 60–70대: 아무 자리 한 사람의 나이만 바꾼다.
     */
    private void ageTwist(Scenario s, List<Interviewee> out, Random r, boolean rewritten) {
        var traps = new ArrayList<Integer>();
        for (int i = 0; i < out.size(); i++) if (out.get(i).role() == Role.TRAP) traps.add(i);
        AgeTwist t = twist;
        if (t == null) {
            if (r.nextDouble() >= GameConfig.NOTABLE_AGE_CHANCE) return;
            boolean minorOk = AgeData.MINOR_SCENARIOS.contains(s.id()) && !traps.isEmpty();
            t = minorOk && (!rewritten || r.nextBoolean()) ? AgeTwist.MINOR : rewritten ? AgeTwist.ELDER : AgeTwist.NONE;
        }
        if (t == AgeTwist.MINOR && !traps.isEmpty()) {
            int k = traps.get(r.nextInt(traps.size()));
            var p = out.get(k);
            var truth = AgeData.forGender(TruthData.byId(r.nextBoolean() ? "C16_MINOR_ID" : "C16_MINOR"), p.gender());
            out.set(k, new Interviewee(p.code(), p.name(), AgeData.minorClaimed(), p.gender(), ResumeData.byId("A18_TEEN"),
                p.trait(), truth, p.quirkOrNull(), Role.TRAP, AgeData.MINOR_REAL));
        } else if (t == AgeTwist.ELDER) {
            int k = r.nextInt(out.size());
            var p = out.get(k);
            int age = AgeData.ELDER_MIN + r.nextInt(AgeData.ELDER_MAX - AgeData.ELDER_MIN + 1);
            out.set(k, new Interviewee(p.code(), p.name(), age, p.gender(), p.resume(), p.trait(), p.truth(), p.quirkOrNull(),
                p.role(), age));
        }
    }

    /** 역할 하나에 붙는 진실과 이력서. */
    private record Slot(Role role, HiddenTruth truth, Resume resume) {}

    /** 구성대로 진실과 이력서를 고른다. 겹치지 않게 고를 수 없으면(rewritten 이 아닐 때) null. */
    private static List<Slot> slots(Scenario s, Mix mix, Random r, boolean rewritten) {
        String need = s.realNeed().iterator().next();
        var used = new ArrayList<String>();
        var out = new ArrayList<Slot>();

        // 부풀린 이력: realNeed 를 배신하는 결함. 둘이면 후보 두 개를 다 쓴다.
        var trapIds = new ArrayList<>(TruthData.TRAP_FOR_NEED.get(need));
        if (r.nextDouble() >= GameConfig.TRAP_PRIMARY) Collections.reverse(trapIds);
        for (int k = 0; k < mix.count(Role.TRAP); k++) {
            HiddenTruth trap = TruthData.byId(trapIds.get(k % trapIds.size()));
            Resume res = handleResume(trap, used, rewritten, r);
            if (res == null) return null;
            out.add(new Slot(Role.TRAP, trap, res));
            used.add(res.id());
        }

        // 숨은 적임자: 태그가 realNeed 와 맞는 GEM.
        var gems = new ArrayList<>(TruthData.ALL.stream()
            .filter(t -> t.kind() == TruthKind.GEM && t.matches(s.realNeed())).toList());
        if (gems.isEmpty()) throw new IllegalStateException(s.id() + "에 맞는 숨은 적임자 후보가 없습니다.");
        Collections.shuffle(gems, r);
        for (int k = 0; k < mix.count(Role.GEM); k++) {
            Slot slot = null;
            for (var g : gems) {
                var res = pickResume(g, used, false, r);
                if (res != null && out.stream().noneMatch(x -> x.truth().id().equals(g.id()))) {
                    slot = new Slot(Role.GEM, g, res);
                    break;
                }
            }
            if (slot == null && rewritten) {
                var g = gems.get(k % gems.size());
                slot = new Slot(Role.GEM, g, pickResume(g, used, true, r));
            }
            if (slot == null) return null;
            out.add(slot);
            used.add(slot.resume().id());
        }

        // 무난한 지원자: 대개 정직하고 무해한 사람, 가끔 절박한 사람.
        for (int k = 0; k < mix.count(Role.BASE); k++) {
            String first = r.nextDouble() < GameConfig.BASE_HONEST ? "C11_EMPTY_HONEST" : "C12_DESPERATE";
            String second = first.equals("C11_EMPTY_HONEST") ? "C12_DESPERATE" : "C11_EMPTY_HONEST";
            Slot slot = null;
            for (String id : List.of(first, second)) {
                var t = TruthData.byId(id);
                var res = pickResume(t, used, false, r);
                if (res != null) {
                    slot = new Slot(Role.BASE, t, res);
                    break;
                }
            }
            if (slot == null && rewritten) {
                var t = TruthData.byId(first);
                slot = new Slot(Role.BASE, t, pickResume(t, used, true, r));
            }
            if (slot == null) return null;
            out.add(slot);
            used.add(slot.resume().id());
        }
        return out;
    }

    /** 진실에 딸린 이력서 중 아직 쓰지 않은 것. 다 썼으면 reuse 일 때만 아무거나, 아니면 null. */
    private static Resume pickResume(HiddenTruth t, List<String> used, boolean reuse, Random r) {
        var fresh = t.resumeIds().stream().filter(id -> !used.contains(id)).toList();
        var pool = fresh.isEmpty() ? (reuse ? t.resumeIds() : List.<String>of()) : fresh;
        return pool.isEmpty() ? null : ResumeData.byId(pool.get(r.nextInt(pool.size())));
    }

    /** 결함의 trigger 단어가 적힌 이력서를 고른다. 손잡이 없는 결함은 운빨이 되기 때문이다. */
    private static Resume handleResume(HiddenTruth trap, List<String> used, boolean reuse, Random r) {
        var options = trap.resumeIds().stream().map(ResumeData::byId)
            .filter(res -> hasHandle(trap, res)).toList();
        if (options.isEmpty())
            throw new IllegalStateException(trap.id() + "의 이력서에 손잡이(trigger 단어)가 없습니다.");
        var fresh = options.stream().filter(res -> !used.contains(res.id())).toList();
        var pool = fresh.isEmpty() ? (reuse ? options : List.<Resume>of()) : fresh;
        return pool.isEmpty() ? null : pool.get(r.nextInt(pool.size()));
    }

    public static boolean hasHandle(HiddenTruth truth, Resume resume) {
        return truth.probes().stream().filter(Probe::liar)
            .flatMap(p -> p.triggerWords().stream()).anyMatch(resume::mentions);
    }

    private static Quirk pickQuirk(Tone tone, Trait trait, HiddenTruth truth, Random r) {
        double knows = tone == Tone.SECRET ? GameConfig.KNOWS_IN_SECRET : GameConfig.KNOWS_IN_MUNDANE;
        var order = new ArrayList<Quirk>();
        if (r.nextDouble() < knows) order.add(QuirkData.byId("D4_KNOWS"));
        var others = new ArrayList<>(QuirkData.ALL.stream().filter(q -> !q.id().equals("D4_KNOWS")).toList());
        Collections.shuffle(others, r);
        order.addAll(others);
        for (var q : order)
            if (QuirkData.allowed(q.id(), trait.id(), truth.id())) return q;
        return null;
    }

    private static int age(Resume res, Random r) {
        return res.minAge() + r.nextInt(res.maxAge() - res.minAge() + 1);
    }
}
