package ai;

import core.InterviewSession;
import core.Selection;
import data.AgeData;
import data.StoryData;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Pattern;
import model.Lang;
import model.NamePool;
import model.Probe;
import model.Story;
import model.Tone;

/**
 * 90일 이야기. 줄거리는 Java가 역할·면접 기록에 맞게 정하고, 우연 사건도 Java가 한 사람에 하나씩 뽑는다.
 * 채용자 6줄: 첫 주 → 이력서의 실제가 드러남 → 우연 사건 → 주변 사람의 말 → 전환점 → 결말.
 * 탈락자 3줄씩: 새 일터의 일 → 면접에서 못 본 진짜 모습 → 결말.
 * 모델은 그 줄거리대로 쓰고 한 줄 평을 붙인다. 검사에 걸리면 보고서는 미리 쓴 문장으로 돌아간다.
 */
public final class StoryWriter {
    private StoryWriter() {}

    static final int HIRE_LINES = 6, ELSEWHERE_LINES = 3;
    static final int HIRE_MAX = 45, ELSEWHERE_MAX = 38, COMMENT_MAX = 30;
    /** 영어판 글자 수 상한. 화면 폭이 같으려면 영어는 한글의 두 배쯤이다. */
    static final int HIRE_MAX_EN = 110, ELSEWHERE_MAX_EN = 95, COMMENT_MAX_EN = 80;

    /** 모델에 보낼 글과 검사에 쓸 이름. musts 는 면접 기록에서 나온, 이야기에 반드시 들어가야 하는 일이다. */
    public record Plan(String prompt, String hiredName, List<String> rejectedNames, List<String> events, List<Must> musts) {}

    /**
     * 꼭 들어갈 일. person 은 -1 이면 채용자, 0 부터는 탈락자 순서. 모델 문장에 keyword 가 없으면 line 번째 문장을 sentence 로 바꾼다.
     * 위법 소지 질문과 무너뜨린 면접의 뒷일은 모델이 빼먹어도 이야기에서 사라지지 않는다.
     */
    public record Must(int person, String keyword, String sentence, int line) {
        String ask() { return Lang.en() ? sentence.replaceAll("\\.$", "") : sentence.replaceAll("습니다\\.$", "다"); }
    }

    /** 90일 이야기에 나오면 안 되는 기간("1년째", "6개월째", "6개월을 버텼다"). */
    static final Pattern TOO_LONG = Pattern.compile(
        "(?:\\d+\\s*년|(?:[4-9]|1\\d)\\s*개월|반년)\\s*(?:째|넘게|(?:을|를|간|동안|이나)?\\s*(?:버텼|버티|채웠|지났|넘겼))");

    /** 모델이 줄거리의 주어를 그대로 옮겨 쓴 말("채용자는", "탈락자가"). 보고서에서는 주어를 생략한다. */
    static final Pattern ROLE_WORD = Pattern.compile("(?:채용자|탈락자)(?:는|가|의)\\s+");

    /** 영어판: 90일보다 긴 기간("two years later", "stayed for six months", "a year on"). */
    static final Pattern TOO_LONG_EN = Pattern.compile(
        "\\b(?:(?:\\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|half a)\\s+years?"
        + "|(?:[4-9]|1\\d|four|five|six|seven|eight|nine|ten|eleven|twelve)\\s+months?)"
        + "\\s+(?:later|in|on|passed|went by|had passed|straight|running)\\b"
        + "|\\b(?:stayed|lasted|endured|held on|stuck it out|kept at it|worked there)\\s+(?:for\\s+)?"
        + "(?:(?:\\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|half a)\\s+years?"
        + "|(?:[4-9]|1\\d|four|five|six|seven|eight|nine|ten|eleven|twelve)\\s+months?)\\b",
        Pattern.CASE_INSENSITIVE);

    /** 영어판: 문장 첫머리에 모델이 붙인 주어("The new hire", "The rejected applicant"). 떼고 첫 글자를 대문자로 올린다. */
    static final Pattern ROLE_WORD_EN = Pattern.compile(
        "^(?:the )?(?:new hire|hire|rejected applicant|applicant)(?:'s)?\\s+", Pattern.CASE_INSENSITIVE);

    static final Map<String, Object> SCHEMA = schema();

    private static Map<String, Object> schema() {
        var text = Map.of("type", "string");
        var three = Map.of("type", "array", "items", text, "minItems", ELSEWHERE_LINES, "maxItems", ELSEWHERE_LINES);
        var props = new LinkedHashMap<String, Object>();
        props.put("hire", Map.of("type", "array", "items", text, "minItems", HIRE_LINES, "maxItems", HIRE_LINES));
        props.put("rejected", Map.of("type", "array", "items", three));
        props.put("comment", text);
        return Map.of("type", "object", "properties", props, "required", List.of("hire", "rejected", "comment"));
    }

    /** 입사를 거절했으면 이야기를 쓰지 않는다(거절 기록만 남는다). */
    public static Optional<Plan> plan(Selection sel, Random r) {
        if (sel.refused()) return Optional.empty();
        if (Lang.en()) return Optional.of(planEn(sel, r));
        var tone = sel.scenario().tone();
        var pool = new ArrayList<>(StoryData.events(tone));
        var events = new ArrayList<String>();
        for (int k = 0; k <= sel.rejected().size(); k++) events.add(pool.remove(r.nextInt(pool.size())));
        // 채용자의 우연 사건은 일터 사건이 있으면 그것으로 바꾼다. 등급과 근무 지표가 같은 사건을 본다.
        if (sel.incident() != null) events.set(0, sel.incident().text());
        var musts = musts(sel);
        var hl = StoryData.hireLabels(tone);
        var el = StoryData.elsewhereLabels(tone);

        var sc = sel.scenario();
        var hired = sel.hired();
        var who = hired.who();
        var res = who.resume();
        var b = new StringBuilder();
        b.append("90일 뒤 보고서에 들어갈 문장을 씁니다. 아래 설정에 없는 사람·회사는 만들지 않습니다.\n\n");
        b.append("[배경] ").append(sc.org()).append(' ').append(sc.role()).append(". 보고서를 쓰는 사람: ")
            .append(sc.interviewerIdentity()).append(". ").append(toneText(tone)).append('\n');
        b.append("[채용자] ").append(who.name()).append(", ")
            .append(who.minor() ? "이력서 " + who.age() + "세(실제 " + who.realAge() + "세)" : who.age() + "세")
            .append(' ').append(who.gender().label()).append(". 이력서: ")
            .append(res.slot1Career()).append(" / ").append(res.slot2Skill()).append(" / ").append(res.slot3Pitch()).append('\n');
        b.append("- 숨긴 사정: ").append(who.truth().truthHint()).append('\n');
        b.append("- 면접 기록: ").append(record(hired)).append('\n');
        b.append("- 90일 근무 지표: ").append(sel.metrics().text(tone)).append(". 이야기가 이 숫자와 어긋나지 않게 쓴다.\n");
        b.append("- hire ").append(HIRE_LINES).append("문장의 줄거리(문장마다 25–40자, 그날의 장면 하나):\n");
        var beats = hireBeats(sel, events.getFirst(), must(musts, -1));
        for (int k = 0; k < beats.size(); k++)
            b.append("  ").append(k + 1).append(") ").append(hl.get(k)).append(": ").append(beats.get(k)).append('\n');

        var rejectedNames = new ArrayList<String>();
        var endings = elsewhereEndings(sel);
        for (int k = 0; k < sel.rejected().size(); k++) {
            var x = sel.rejected().get(k);
            rejectedNames.add(x.who().name());
            b.append("[탈락자 ").append(k + 1).append("] ").append(x.who().name()).append('(').append(x.who().gender().label()).append("). 숨긴 사정: ")
                .append(x.who().truth().truthHint()).append('\n');
            b.append("- 면접 기록: ").append(record(x)).append('\n');
            b.append("- rejected ").append(ELSEWHERE_LINES).append("문장의 줄거리(문장마다 20–32자):\n");
            var rb = rejectedBeats(x, events.get(k + 1), must(musts, k), endings.get(k));
            for (int j = 0; j < rb.size(); j++)
                b.append("  ").append(j + 1).append(") ").append(el.get(j)).append(": ").append(rb.get(j)).append('\n');
        }
        b.append("[등급] ").append(sel.grade().name()).append("\n\n");
        b.append("""
            쓸 것: hire 6문장, rejected 는 탈락자 1, 2 순서로 3문장씩, comment 는 이번 채용을 두고 채용 담당자에게 보내는 냉소적인 한 줄 평(24자 이내).
            comment 는 면접 기록이나 줄거리에 있는 일 하나를 짚는다. '검증 없는 채용'처럼 어느 채용에나 붙는 말은 쓰지 않는다.
            규칙
            1. 줄거리의 순서와 결말을 그대로 따른다. 결말을 뒤집지 않는다. 채용자는 6번째 문장 전에는 회사를 떠나지 않고, 떠나겠다고 하지도 않는다.
               모든 일은 면접 뒤 90일 안에 있었다. 90일보다 긴 기간이 지났다고 쓰지 않는다. 줄거리의 주어(채용자, 탈락자)를 바꾸지 않는다.
               줄거리의 '채용자', '탈락자'는 누가 한 일인지 알려 주는 말이다. 문장에는 이 말을 쓰지 않고 주어를 생략한다.
            2. 문장마다 그날 있었던 장면 하나를 쓴다. 누가 무엇을 했는지 구체적으로 쓰고, '상황', '능력', '바탕으로', '적응했다' 같은 요약하는 말은 쓰지 않는다.
               일터는 배경에 맞게 쓴다. 가게면 가게, 사무실이면 사무실이다. 줄거리에 적힌 실제 내용은 장면으로 바꿔 쓰고 그대로 베끼지 않는다.
            3. 문장은 '~했습니다'로 끝낸다. 다른 사람의 말은 '~라고 했습니다'로 옮긴다. 감정을 설명하지 않는다. 시각·횟수 같은 작은 숫자는 써도 되지만 경력·나이는 설정 그대로 쓴다.
            4. 문장 앞에 시점을 쓰지 않는다. 사람 이름을 쓰지 않는다. 탈락자의 일을 채용자 문장에 쓰지 않는다.
            5. 따옴표, 괄호, 이모지, 영어를 쓰지 않는다.
            문체 예: 인수인계 문서를 읽고 질문을 하나도 하지 않았습니다. / 장애 0건. 회의에서는 한 번 말했습니다. / 손님이 먼저 사과했습니다.
            """);
        return Optional.of(new Plan(b.toString(), who.name(), List.copyOf(rejectedNames), List.copyOf(events), musts));
    }

    /** 영어판 이야기 프롬프트. 줄거리·규칙은 한국어판과 같다. */
    private static Plan planEn(Selection sel, Random r) {
        var tone = sel.scenario().tone();
        var pool = new ArrayList<>(StoryData.events(tone));
        var events = new ArrayList<String>();
        for (int k = 0; k <= sel.rejected().size(); k++) events.add(pool.remove(r.nextInt(pool.size())));
        if (sel.incident() != null) events.set(0, sel.incident().text());
        var musts = musts(sel);
        var hl = StoryData.hireLabels(tone);
        var el = StoryData.elsewhereLabels(tone);

        var sc = sel.scenario();
        var hired = sel.hired();
        var who = hired.who();
        var res = who.resume();
        var b = new StringBuilder();
        b.append("Write the sentences for the 90-day report. Don't invent people or companies that aren't in the setup below.\n\n");
        b.append("[Setting] ").append(sc.title()).append(". Written by: the ").append(sc.interviewerIdentity()).append(". ")
            .append(toneText(tone)).append('\n');
        b.append("[Hire] ").append(who.name()).append(", ")
            .append(who.minor() ? "resume says " + who.age() + " (actually " + who.realAge() + ")" : String.valueOf(who.age()))
            .append(", ").append(who.gender().label()).append(". Resume: ")
            .append(res.slot1Career()).append(" / ").append(res.slot2Skill()).append(" / ").append(res.slot3Pitch()).append('\n');
        b.append("- Hidden circumstance: ").append(who.truth().truthHint()).append('\n');
        b.append("- Interview record: ").append(record(hired)).append('\n');
        b.append("- 90-day work numbers: ").append(sel.metrics().text(tone)).append(". Keep the story consistent with these numbers.\n");
        b.append("- Plot for the ").append(HIRE_LINES).append(" hire sentences (each 40-80 characters, one scene from that day):\n");
        var beats = hireBeats(sel, events.getFirst(), must(musts, -1));
        for (int k = 0; k < beats.size(); k++)
            b.append("  ").append(k + 1).append(") ").append(hl.get(k)).append(": ").append(beats.get(k)).append('\n');

        var rejectedNames = new ArrayList<String>();
        var endings = elsewhereEndings(sel);
        for (int k = 0; k < sel.rejected().size(); k++) {
            var x = sel.rejected().get(k);
            rejectedNames.add(x.who().name());
            b.append("[Rejected ").append(k + 1).append("] ").append(x.who().name()).append(" (").append(x.who().gender().label())
                .append("). Hidden circumstance: ").append(x.who().truth().truthHint()).append('\n');
            b.append("- Interview record: ").append(record(x)).append('\n');
            b.append("- Plot for the ").append(ELSEWHERE_LINES).append(" rejected sentences (each 35-70 characters):\n");
            var rb = rejectedBeats(x, events.get(k + 1), must(musts, k), endings.get(k));
            for (int j = 0; j < rb.size(); j++)
                b.append("  ").append(j + 1).append(") ").append(el.get(j)).append(": ").append(rb.get(j)).append('\n');
        }
        b.append("[Grade] ").append(sel.grade().name()).append("\n\n");
        b.append("""
            Write: hire, 6 sentences; rejected, 3 sentences each for rejected 1 and 2 in order; comment, a dry, cynical one-line note to the hiring manager about this hire (under 12 words).
            comment points at one thing from the interview record or the plot. Don't write lines that would fit any hire, such as "hired without checking".
            Rules
            1. Follow the plot's order and ending exactly. Don't reverse the ending. The hire doesn't leave the company, or say they will, before sentence 6.
               Everything happened within 90 days of the interview. Don't write that more than 90 days passed. Don't change who does what in the plot.
               "The hire" and "rejected applicant" in the plot only tell you whose story it is. Don't write those words; leave out the subject, the way a work log does.
            2. Each sentence is one scene from that day. Say concretely who did what; don't use summary words like "situation", "skills", "based on" or "adapted".
               Fit the workplace to the setting: a shop is a shop, an office is an office. Turn the facts in the plot into scenes; don't copy them word for word.
               Show ordinary work and talk. Don't fill sentences with someone standing still, freezing or staring.
            3. Past tense. Report what others said as "said ...", without quotation marks. Don't explain feelings. Small numbers such as times and counts are fine, but work history and age stay as in the setup.
            4. No time labels at the start. No names, no he or she. Don't put a rejected applicant's actions in a hire sentence.
            5. No quotation marks, parentheses, emoji or Korean.
            Style examples: Read the handover notes and asked no questions. / Zero outages. Spoke once in meetings. / The customer apologized first.
            """);
        return new Plan(b.toString(), who.name(), List.copyOf(rejectedNames), List.copyOf(events), musts);
    }

    private static Must must(List<Must> musts, int person) {
        return musts.stream().filter(m -> m.person() == person).findFirst().orElse(null);
    }

    /** 면접 기록에서 나온 뒷일. 위법 소지 질문은 문의로, 무너뜨리거나 화나게 한 탈락자는 면접 후기로 이어진다. 모두 첫 문장에 둔다. */
    static List<Must> musts(Selection sel) {
        var out = new ArrayList<Must>();
        var h = sel.hired();
        if (Lang.en()) {
            // 영어판은 나라를 정하지 않으므로 기관 이름 대신 일반적인 말을 쓴다.
            if (!h.illegalAsks().isEmpty())
                out.add(new Must(-1, "HR", "Asked HR about the interview question on " + h.illegalAsks().getFirst().topic() + ".", 0));
            for (int k = 0; k < sel.rejected().size(); k++) {
                var x = sel.rejected().get(k);
                if (!x.illegalAsks().isEmpty())
                    out.add(new Must(k, "labor", "Asked a labor rights office about the interview question on "
                        + x.illegalAsks().getFirst().topic() + ".", 0));
                else if (x.wasBroken() || x.everAngry())
                    out.add(new Must(k, "review", "Posted a review of that interview on a job forum the same day.", 0));
            }
            return List.copyOf(out);
        }
        if (!h.illegalAsks().isEmpty())
            out.add(new Must(-1, "문의", "면접에서 받은 " + h.illegalAsks().getFirst().topic() + " 질문을 인사 담당에게 문의했습니다.", 0));
        for (int k = 0; k < sel.rejected().size(); k++) {
            var x = sel.rejected().get(k);
            if (!x.illegalAsks().isEmpty())
                out.add(new Must(k, "문의", "면접에서 받은 " + x.illegalAsks().getFirst().topic() + " 질문을 노동청에 문의했습니다.", 0));
            else if (x.wasBroken() || x.everAngry())
                out.add(new Must(k, "후기", "그날 면접 후기를 취업 커뮤니티에 올렸습니다.", 0));
        }
        return List.copyOf(out);
    }

    private static String toneText(Tone tone) {
        if (Lang.en())
            return tone == Tone.SECRET
                ? "Voice: a classified agency's after-action audit memo. Dry and cold; never explain why."
                : "Voice: a dry work memo from the manager or owner.";
        return tone == Tone.SECRET
            ? "말투: 기밀 기관의 사후 감사 공문. 건조하고 서늘하게, 이유를 설명하지 않는다."
            : "말투: 점장이나 대표가 쓰는 건조한 근무 메모.";
    }

    /** 면접에서 실제로 있었던 일. 주장마다 드러났는지, 무너지거나 화냈는지, 위법 소지 질문을 받았는지. */
    static String record(InterviewSession s) {
        if (Lang.en()) return recordEn(s);
        var parts = new ArrayList<String>();
        for (Probe p : s.who().truth().probes()) {
            boolean asked = s.timesProbed(p) > 0 || s.clues().stream().anyMatch(c -> c.claim().equals(p.claim()));
            String state = !asked ? "확인 안 함" : !s.revealed(p) ? "물었으나 흐지부지" : p.liar() ? "거짓으로 드러남" : "사실로 확인됨";
            parts.add("'" + p.claim() + "' " + state);
        }
        if (s.baitConfessed()) parts.add("숨긴 사정을 스스로 털어놓음");
        if (s.wasBroken()) parts.add("압박에 무너져 다 털어놓음");
        else if (s.everAngry()) parts.add("면접관에게 화를 냄");
        var topics = new LinkedHashSet<String>();
        for (var a : s.illegalAsks()) topics.add(a.topic());
        for (String t : topics) parts.add("면접관이 직무와 무관한 " + t + "을(를) 물음");
        if (s.turnsUsed() <= 1) parts.add("거의 묻지 않음");
        return String.join(", ", parts);
    }

    private static String recordEn(InterviewSession s) {
        var parts = new ArrayList<String>();
        for (Probe p : s.who().truth().probes()) {
            boolean asked = s.timesProbed(p) > 0 || s.clues().stream().anyMatch(c -> c.claim().equals(p.claim()));
            String state = !asked ? "not checked" : !s.revealed(p) ? "asked, but it fizzled out"
                : p.liar() ? "turned out false" : "confirmed true";
            parts.add("\"" + p.claim() + "\" " + state);
        }
        if (s.baitConfessed()) parts.add("came clean about the hidden circumstance on their own");
        if (s.wasBroken()) parts.add("broke under pressure and told everything");
        else if (s.everAngry()) parts.add("got angry at the interviewer");
        var topics = new LinkedHashSet<String>();
        for (var a : s.illegalAsks()) topics.add(a.topic());
        for (String t : topics) parts.add("the interviewer asked about " + t + ", which has nothing to do with the job");
        if (s.turnsUsed() <= 1) parts.add("barely asked anything");
        return String.join(", ", parts);
    }

    /**
     * 채용자 6문장의 줄거리: 첫 주 → 이력서의 실제가 드러남 → 우연 사건 → 주변 사람의 말 → 전환점 → 결말.
     * 우연 사건은 일터 사건(IncidentData)이 있으면 그것이다. 나이를 속인 미성년자는 나이가 드러나 계약 해지로 끝난다.
     * 둘째 문장은 면접에서 확인하지 않은 주장을 먼저 고른다. 면접에서 놓친 것이 일터에서 드러나게 하려는 것이다.
     * 전환점과 결말은 역할(부풀린 이력·숨은 적임자·무난한 지원자)과 면접에서 드러낸 것(거짓·실력·털어놓은 사정)에 따라 갈린다.
     */
    static List<String> hireBeats(Selection sel, String event, Must must) {
        if (Lang.en()) return hireBeatsEn(sel, event, must);
        var h = sel.hired();
        var who = h.who();
        var t = who.truth();
        boolean fit = t.matches(sel.scenario().realNeed());
        String need = "'" + sel.scenario().realNeedText() + "'";
        // 1인 법인의 첫 직원에게는 동료가 없다. 말하는 사람은 거래처나 손님이다.
        boolean alone = sel.scenario().id().equals("SOLO_FIRST");
        String other = sel.scenario().tone() == Tone.SECRET ? "같은 부서 요원이나 감독관 한 사람"
            : alone ? "거래처 담당자나 손님 한 사람" : "같이 일하는 동료나 손님 한 사람";
        String speaker = alone ? " 말한 사람을 '거래처 담당자가', '손님이'처럼 밝힌다. 동료는 없다."
            : " 말한 사람을 '동료가', '손님이'처럼 밝힌다.";
        String first = must != null ? must.ask() + "."
            : h.wasBroken() ? "첫 주. 면접에서 무너졌던 일 때문에 면접관을 피한다."
            : h.everAngry() ? "첫 주. 면접에서 생긴 앙금으로 면접관과 말을 아낀다."
            : "첫 주에 보인 모습. 성격이 드러나는 장면 하나.";
        String chance = sel.incident() != null ? sel.incident().text()
            : "'" + event + "'. 이 일이 일어났을 때 채용자가 한 일.";
        if (who.minor()) {
            // 나이를 속인 미성년자: 첫 주 → 우연 사건 → 주변 사람의 말 → 나이가 드러남 → 경찰·노동청 → 계약 해지.
            Probe age = t.probes().getFirst();
            String reveal = h.revealed(age)
                ? "면접에서 들은 대로 채용자는 실제로 " + who.realAge() + "세다. 일터가 친권자 동의서를 받으려다 부모에게 연락이 간다."
                : AgeData.reveal(who);
            return List.of(first, chance, other + AgeData.minorRemark() + speaker, reveal,
                AgeData.trouble(who, sel.scenario().id()), AgeData.minorEnd());
        }
        String reveal, remark, turn, end;
        switch (who.role()) {
            case TRAP -> {
                // 누가 무엇을 속였는지 모델이 헷갈리지 않게, 거짓 주장과 실제 내용을 그대로 준다. 실수한 사람은 채용자다.
                boolean exposed = h.mismatchCount() > 0;
                Probe lie = claim(h, true, false);
                reveal = lie == null ? "숨긴 사정이 일하는 모습에 처음 비친다."
                    : h.revealed(lie)
                        ? "면접에서 드러난 거짓 그대로다. 이력서의 '" + lie.claim() + "', 실제로는 '" + bare(lie.truth()) + "'. 알고 뽑았기에 첫 일부터 옆에서 확인한다."
                        : "면접에서 묻지 않은 이력서의 '" + lie.claim() + "'. 실제로는 '" + bare(lie.truth()) + "'. 일을 맡기자 이 차이가 처음 드러난다.";
                remark = other + "이 채용자의 이력서와 실제 일솜씨가 다르다는 투로 한 말." + speaker;
                turn = "채용자가 맡은 일에서 큰 실수를 낸다. 원인은 숨긴 사정이다.";
                end = exposed ? "면접에서 거짓을 알았기에 미리 확인하는 단계를 두었고, 채용자의 실수는 크게 번지지 않았다."
                              : "아무도 대비하지 못해 채용자의 실수로 일이 커졌다.";
            }
            case GEM -> {
                boolean found = h.gemCount() > 0;
                Probe real = claim(h, false, found);
                String fact = real == null ? "숨긴 실력" : "'" + bare(real.truth()) + "'";
                // 실제 내용은 지난 일이다. 모델이 지난 일(건어물 떼 오기 등)을 이 일터에서 다시 하는 장면으로 옮기지 않게 한다.
                reveal = (found ? "면접에서 확인한 실력이 이 일터의 첫 일에서 쓰인다." : "면접에서 아무도 묻지 않은 실력이 이 일터의 일에서 처음 비친다.")
                    + " 그 실력이 나온 지난 일: " + fact + ". 지난 일을 이 일터에서 다시 하는 장면으로 쓰지 않는다.";
                remark = other + "이 채용자를 다시 보게 됐다는 투로 한 말." + speaker;
                turn = fit ? "채용자가 그 실력으로 다른 사람이 못 푼 일을 해결한다." : "실력은 좋지만 이 자리의 일과 조금씩 어긋난다.";
                end = fit ? "채용자가 이 자리에 정말 필요했던 " + need + "다운 장면을 보여 준다. 이 말과 그 안의 숫자를 그대로 옮겨 쓰지 않는다."
                          : "일은 잘하지만, 결정적인 순간에 이 자리가 정말 필요로 한 " + need + "과는 거리가 있었음이 드러난다.";
            }
            default -> {
                if (t.emotional()) {
                    reveal = h.baitConfessed() ? "면접에서 털어놓은 사정을 아는 회사가 근무 시간을 조정해 준다."
                                               : "숨긴 사정이 근무 중에 처음 비친다. 아무도 이유를 모른다.";
                    remark = other + "이 채용자를 걱정하는 투로 한 말." + speaker;
                    turn = "숨긴 사정 때문에 흔들리기 시작한다.";
                    end = h.baitConfessed() ? "면접에서 털어놓은 사정을 회사가 알고 있었기에, 배려를 받고 버틴다."
                                            : "회사는 너무 늦게 알았다. 결국 자리를 비운다.";
                } else {
                    Probe p = t.probes().getFirst();
                    reveal = "이력서에 적은 '" + p.claim() + "' 그대로 일한다. 더 잘하지도 못하지도 않는다.";
                    remark = other + "이 채용자를 무난하다는 투로 한 말." + speaker;
                    turn = "눈에 띄지 않게 맡은 일을 해낸다.";
                    end = fit ? "채용자가 이 자리에 정말 필요했던 " + need + "다운 장면을 보여 준다. 이 말과 그 안의 숫자를 그대로 옮겨 쓰지 않는다."
                              : "큰 문제는 없었지만, 결정적인 순간에 이 자리가 정말 필요로 한 " + need + "과는 거리가 있었음이 드러난다.";
                }
            }
        }
        return List.of(first, reveal, chance, remark, turn, end);
    }

    /** 영어판 채용자 줄거리. 갈래는 한국어판(hireBeats)과 같다. */
    private static List<String> hireBeatsEn(Selection sel, String event, Must must) {
        var h = sel.hired();
        var who = h.who();
        var t = who.truth();
        boolean fit = t.matches(sel.scenario().realNeed());
        String need = "\"" + sel.scenario().realNeedText() + "\"";
        boolean alone = sel.scenario().id().equals("SOLO_FIRST");
        String other = sel.scenario().tone() == Tone.SECRET ? "Something an agent from the same unit or a supervisor said"
            : alone ? "Something a client contact or a customer said" : "Something a coworker or a customer said";
        String speaker = alone ? " Name who said it, as in \"a client contact said\" or \"a customer said\". There are no coworkers."
            : " Name who said it, as in \"a coworker said\" or \"a customer said\".";
        String first = must != null ? must.ask() + "."
            : h.wasBroken() ? "The first week. Avoids the interviewer after breaking down in the interview."
            : h.everAngry() ? "The first week. Says little to the interviewer, still sore from the interview."
            : "How the hire came across in the first week. One scene that shows their personality.";
        String chance = sel.incident() != null ? sel.incident().text()
            : "\"" + event + "\". What the hire did when this happened.";
        if (who.minor()) {
            Probe age = t.probes().getFirst();
            String reveal = h.revealed(age)
                ? "As heard in the interview, the hire is really " + who.realAge() + ". Trying to get a parental consent form, the workplace ends up calling the parents."
                : AgeData.reveal(who);
            // 영어 발언 문장은 동사부터 이어지므로 말한 사람만 주어로 둔다.
            String by = sel.scenario().tone() == Tone.SECRET ? "An agent from the same unit or a supervisor"
                : alone ? "A client contact or a customer" : "A coworker or a customer";
            return List.of(first, chance, by + AgeData.minorRemark() + speaker, reveal,
                AgeData.trouble(who, sel.scenario().id()), AgeData.minorEnd());
        }
        String reveal, remark, turn, end;
        String fitEnd = "The hire shows a scene that fits " + need + ", what this job really needed. Don't copy those words or the numbers in them.";
        switch (who.role()) {
            case TRAP -> {
                boolean exposed = h.mismatchCount() > 0;
                Probe lie = claim(h, true, false);
                reveal = lie == null ? "The hidden circumstance first shows in the work."
                    : h.revealed(lie)
                        ? "The same lie that came out in the interview. Resume: \"" + lie.claim() + "\"; actually: \"" + bare(lie.truth())
                            + "\". Hired knowing it, so the first tasks are checked side by side."
                        : "Resume: \"" + lie.claim() + "\", never asked about in the interview. Actually: \"" + bare(lie.truth())
                            + "\". The gap first shows when the work is handed over.";
                remark = other + ", to the effect that the hire's resume and actual work don't match." + speaker;
                turn = "The hire makes a big mistake on an assigned task. The cause is the hidden circumstance.";
                end = exposed ? "Knowing about the lie from the interview, there was an extra check in place, and the hire's mistake didn't spread far."
                              : "No one was ready for it, and the hire's mistake grew into a bigger problem.";
            }
            case GEM -> {
                boolean found = h.gemCount() > 0;
                Probe real = claim(h, false, found);
                String fact = real == null ? "the hidden skill" : "\"" + bare(real.truth()) + "\"";
                reveal = (found ? "The skill confirmed in the interview gets used on the first task here."
                                : "A skill nobody asked about in the interview first shows in the work here.")
                    + " The past work that skill comes from: " + fact + ". Don't write it as a scene of redoing that past work here.";
                remark = other + ", to the effect that they see the hire differently now." + speaker;
                turn = fit ? "The hire uses that skill to fix something no one else could."
                           : "The skill is good, but keeps missing what this job needs, a little at a time.";
                end = fit ? fitEnd
                          : "The work is good, but at the deciding moment it turns out to be some way from " + need + ", what this job really needed.";
            }
            default -> {
                if (t.emotional()) {
                    reveal = h.baitConfessed() ? "Knowing the circumstance admitted in the interview, the company adjusts the hire's hours."
                                               : "The hidden circumstance first shows at work. No one knows why.";
                    remark = other + ", sounding worried about the hire." + speaker;
                    turn = "The hidden circumstance starts to shake the hire.";
                    end = h.baitConfessed() ? "Because the company knew from the interview, the hire gets some slack and holds on."
                                            : "The company found out too late. In the end, the hire stops showing up.";
                } else {
                    Probe p = t.probes().getFirst();
                    reveal = "Works exactly as the resume's \"" + p.claim() + "\" says. No better, no worse.";
                    remark = other + ", calling the hire fine, nothing special." + speaker;
                    turn = "Gets the assigned work done without standing out.";
                    end = fit ? fitEnd
                              : "Nothing went badly, but at the deciding moment it turns out to be some way from " + need + ", what this job really needed.";
                }
            }
        }
        return List.of(first, reveal, chance, remark, turn, end);
    }

    /** 탈락자 3문장의 줄거리: 새 일터의 일 → 면접에서 못 본 진짜 모습 → 결말. 진짜 모습은 면접에서 확인하지 않은 주장을 먼저 고른다. */
    static List<String> rejectedBeats(InterviewSession x, String event, Must must, String ending) {
        if (Lang.en()) return rejectedBeatsEn(x, event, must, ending);
        var who = x.who();
        String first = must != null ? must.ask() + "." : "새로 들어간 일터에서 '" + event + "'. 그때 탈락자가 한 일.";
        String real = switch (who.role()) {
            case TRAP -> {
                Probe lie = claim(x, true, false);
                yield lie == null ? "새 일터에서 숨긴 사정이 드러난다."
                    : (x.revealed(lie) ? "면접에서 드러난 대로" : "면접에서 묻지 않은") + " 이력서의 '" + lie.claim()
                        + "', 실제로는 '" + bare(lie.truth()) + "'. 새 일터에서 이 차이가 드러난다.";
            }
            case GEM -> {
                Probe p = claim(x, false, false);
                yield p == null ? "새 일터에서 진짜 실력이 드러난다."
                    : (x.revealed(p) ? "면접에서 보였던" : "면접에서 묻지 않은") + " 실력이 새 일터에서 드러난다: '" + bare(p.truth()) + "'.";
            }
            case BASE -> who.truth().emotional() ? "숨긴 사정이 새 일터에서 드러난다." : "새 일터 사람들과 지내는 모습 하나. 이력서 그대로 일한다.";
        };
        return List.of(first, real, ending);
    }

    private static List<String> rejectedBeatsEn(InterviewSession x, String event, Must must, String ending) {
        var who = x.who();
        String first = must != null ? must.ask() + "."
            : "At the new workplace, \"" + event + "\". What the rejected applicant did then.";
        String real = switch (who.role()) {
            case TRAP -> {
                Probe lie = claim(x, true, false);
                yield lie == null ? "The hidden circumstance comes out at the new workplace."
                    : (x.revealed(lie) ? "As came out in the interview," : "Never asked about in the interview,") + " the resume's \""
                        + lie.claim() + "\" is actually \"" + bare(lie.truth()) + "\". The gap shows at the new workplace.";
            }
            case GEM -> {
                Probe p = claim(x, false, false);
                yield p == null ? "The real skill comes out at the new workplace."
                    : (x.revealed(p) ? "The skill shown in the interview" : "A skill nobody asked about in the interview")
                        + " comes out at the new workplace: \"" + bare(p.truth()) + "\".";
            }
            case BASE -> who.truth().emotional() ? "The hidden circumstance comes out at the new workplace."
                : "One scene of getting along with people at the new workplace. Works just as the resume says.";
        };
        return List.of(first, real, ending);
    }

    /** 문장 끝 마침표를 뗀다. 줄거리 안에 실제 내용을 따옴표로 넣을 때 쓴다. */
    private static String bare(String text) { return text.strip().replaceAll("[.。]+$", ""); }

    /** 이야기의 전환점에 쓸 주장. revealedFirst 면 면접에서 드러난 것을 먼저, 아니면 확인하지 않은 것을 먼저 고른다. */
    static Probe claim(InterviewSession s, boolean liar, boolean revealedFirst) {
        var list = s.who().truth().probes().stream().filter(p -> p.liar() == liar).toList();
        return list.stream().filter(p -> s.revealed(p) == revealedFirst).findFirst()
            .orElse(list.isEmpty() ? null : list.getFirst());
    }

    /** 탈락자마다 석 달 뒤 결말. 이 자리에 맞는 사람의 성공은 한 명까지(보고서 표 규칙과 같다). */
    static List<String> elsewhereEndings(Selection sel) {
        var out = new ArrayList<String>();
        boolean successUsed = false;
        boolean en = Lang.en();
        for (var x : sel.rejected()) {
            var who = x.who();
            if (en) {
                if (!successUsed && who.truth().matches(sel.scenario().realNeed())) {
                    out.add("Settles in somewhere else and shows a scene that fits \"" + sel.scenario().realNeedText()
                        + "\", what this job really needed. Don't copy those words or the numbers in them.");
                    successUsed = true;
                    continue;
                }
                out.add(switch (who.role()) {
                    case TRAP -> who.minor() ? "The age comes out at the new workplace too and they quit, or this time they put down their real age and find weekend work."
                                             : "What came of it at the new workplace: a warning, a move to another spot, or quitting.";
                    case GEM -> "A scene of the skill being recognized at the new workplace.";
                    case BASE -> who.truth().emotional() ? "Carries the hidden circumstance and looks for other work."
                                                         : "A scene of handling the assigned work at the new workplace without trouble.";
                });
                continue;
            }
            if (!successUsed && who.truth().matches(sel.scenario().realNeed())) {
                out.add("다른 곳에서 자리를 잡고, 이 자리에 정말 필요했던 '" + sel.scenario().realNeedText() + "'다운 장면을 보여 준다. 이 말과 그 안의 숫자를 그대로 옮겨 쓰지 않는다.");
                successUsed = true;
                continue;
            }
            out.add(switch (who.role()) {
                case TRAP -> who.minor() ? "새 일터에서도 나이가 드러나 그만두거나, 이번에는 나이를 그대로 적고 주말 일을 구한다."
                                         : "그 일로 새 일터에서 받은 결과. 경고를 받거나 자리를 옮기거나 그만둔다.";
                case GEM -> "새 일터에서 실력을 인정받는 장면.";
                case BASE -> who.truth().emotional() ? "숨긴 사정을 안고 다른 일을 찾는다." : "새 일터에서 맡은 일을 무난하게 해내는 장면.";
            });
        }
        return out;
    }

    /** 검사와 시연 도구용: 검사에 걸리면 empty. */
    public static Optional<Story> parse(String raw, Plan plan) {
        try {
            return Optional.of(build(raw, plan));
        } catch (ApplicantWriter.Reject e) {
            return Optional.empty();
        }
    }

    /** 모델 응답을 이야기로. 형식·길이·외국 문자·이름 섞임을 거른다. 한 줄 평만 이상하면 비우고 넘어간다. */
    static Story build(String raw, Plan plan) throws ApplicantWriter.Reject {
        Map<?, ?> m;
        try {
            m = Json.object(raw == null ? "" : raw.strip());
        } catch (IOException e) {
            throw new ApplicantWriter.Reject("JSON 아님");
        }
        boolean en = Lang.en();
        var hire = lines(m.get("hire"), HIRE_LINES, en ? HIRE_MAX_EN : HIRE_MAX, "채용자");
        var others = new ArrayList<String>();
        for (String n : plan.rejectedNames()) {
            others.add(n);
            others.add(NamePool.given(n));
        }
        for (String l : hire)
            for (String n : others)
                if (l.contains(n)) throw new ApplicantWriter.Reject("채용자 문장에 탈락자 " + n);

        var rejected = new ArrayList<List<String>>();
        if (!(m.get("rejected") instanceof List<?> rl) || rl.size() != plan.rejectedNames().size())
            throw new ApplicantWriter.Reject("탈락자 수");
        String hiredGiven = NamePool.given(plan.hiredName());
        for (Object o : rl) {
            var three = lines(o, ELSEWHERE_LINES, en ? ELSEWHERE_MAX_EN : ELSEWHERE_MAX, "탈락자");
            for (String l : three)
                if (l.contains(plan.hiredName()) || l.contains(hiredGiven)) throw new ApplicantWriter.Reject("탈락자 문장에 채용자");
            rejected.add(three);
        }
        var seen = new HashSet<String>();
        for (String l : hire) if (!seen.add(l)) throw new ApplicantWriter.Reject("같은 문장");
        for (var three : rejected) for (String l : three) if (!seen.add(l)) throw new ApplicantWriter.Reject("같은 문장");

        for (var must : plan.musts()) {
            List<String> target = must.person() < 0 ? hire : rejected.get(must.person());
            if (target.stream().noneMatch(l -> l.contains(must.keyword())))
                target.set(Math.min(must.line(), target.size() - 1), must.sentence());
        }
        String comment = m.get("comment") instanceof String c ? ApplicantWriter.text(c, en ? COMMENT_MAX_EN : COMMENT_MAX) : null;
        return new Story(hire, rejected, comment == null ? "" : comment);
    }

    private static List<String> lines(Object o, int count, int max, String who) throws ApplicantWriter.Reject {
        if (!(o instanceof List<?> l) || l.size() != count) throw new ApplicantWriter.Reject(who + " 문장 수");
        var out = new ArrayList<String>();
        boolean en = Lang.en();
        for (Object x : l) {
            String s = !(x instanceof String str) ? null
                : en ? capitalize(ROLE_WORD_EN.matcher(ApplicantWriter.dropWhen(str.strip())).replaceFirst(""))
                : ROLE_WORD.matcher(ApplicantWriter.WHEN.matcher(str.strip()).replaceFirst("")).replaceAll("");
            String t = ApplicantWriter.text(s, max);
            if (t == null) throw new ApplicantWriter.Reject(who + " 문장: " + x);
            if (t.contains("(") || t.contains(")")) throw new ApplicantWriter.Reject(who + " 괄호: " + t);
            if ((en ? TOO_LONG_EN : TOO_LONG).matcher(t).find()) throw new ApplicantWriter.Reject(who + " 90일을 넘는 기간: " + t);
            out.add(t);
        }
        return out;
    }

    /** 첫 글자를 대문자로(영어판). */
    static String capitalize(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
