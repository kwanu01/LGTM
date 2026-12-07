package ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import model.HiddenTruth;
import model.Interviewee;
import model.Lang;
import model.NamePool;
import model.Probe;
import model.Resume;
import model.Role;
import model.Scenario;
import model.Tone;
import data.AgeData;
import data.MoveWords;
import data.BackstoryData;

/**
 * 모델이 지원자 한 명을 쓴다. 뼈대는 Java, 내용은 모델이다.
 * Java가 정하는 것: 입장 번호, 역할(부풀린 이력·숨은 적임자·무난한 지원자), 진실의 종류와 공고 적합 태그, 주장 3개의 진위, 성격, 기괴 변주,
 * 나이(나이를 속인 미성년자는 나이 주장과 속인 방법까지).
 * 모델이 쓰는 것: 이름, 이력서 3줄, 주장별 사실과 질문 단어, 몸짓, 고백, 숨긴 것, 90일 보고서 문장.
 * 뼈대는 표에서 조합한 지원자(IntervieweeFactory)에서 가져오고, 검사를 통과하지 못하면 그 표의 지원자가 대신 나간다.
 */
public final class ApplicantWriter {
    private ApplicantWriter() {}

    /** 검사에서 걸린 이유. 로그에 남긴다. */
    static final class Reject extends Exception {
        private static final long serialVersionUID = 1L;
        Reject(String reason) { super(reason, null, false, false); }
    }

    /** 글자 수 상한. 이력서는 면접 화면 오른쪽 칸, 보고서 문장은 보고서 화면 한 줄(100칸 창 기준)에 들어가야 한다. */
    static final int RESUME_MAX = 24, CLAIM_MAX = 30, TRUTH_MAX = 90, TRIGGER_MAX = 12,
        TELL_MAX = 80, CONFESS_MAX = 100, HINT_MAX = 100, REPORT_MAX = 40, ELSEWHERE_MAX = 40;
    /**
     * 영어판의 글자 수 상한. 한글은 한 글자가 두 칸이라, 화면 폭이 같으려면 영어는 글자 수가 대략 두 배다.
     * 이력서 줄은 면접 화면 오른쪽 칸(100칸 창에서 머리 5칸을 뺀 36칸)에 들어가야 한다.
     */
    static final int RESUME_MAX_EN = 36, CLAIM_MAX_EN = 48, TRUTH_MAX_EN = 180, TRIGGER_MAX_EN = 24,
        TELL_MAX_EN = 120, CONFESS_MAX_EN = 220, HINT_MAX_EN = 200, REPORT_MAX_EN = 80, ELSEWHERE_MAX_EN = 80;

    private static int max(int ko, int en) { return Lang.en() ? en : ko; }

    /** 사실인 주장의 실제 내용에 이 말이 들어 있으면 모델이 진위를 거꾸로 쓴 것이다. */
    private static final Pattern DENIES = Pattern.compile(
        "거짓|가짜|허위|부풀|과장|베꼈|베낀|사실이 아니|사실과 다르|미숙|해 본 적이 없|경험이 없|취득하지 않|하지 못했|할 줄 모른|못한다");
    private static final Pattern DENIES_EN = Pattern.compile(
        "\\b(false|fake|made up|exaggerat\\w*|inflated|padded|copied|not true|untrue|isn't true|lied"
        + "|never (actually |really )?(did|done|worked|used|had|held|got|gotten|passed|earned|obtained)"
        + "|no (real )?experience|inexperienced|unskilled"
        + "|(didn't|did not) (actually |really )?(get|pass|earn|finish|take|obtain|complete|hold|have)"
        + "|doesn't know how|does not know how|can't actually|cannot actually"
        + "|(holds?|has|had|have|with) no (\\w+ ){0,2}(certificat\\w*|licen[cs]\\w*|degree|diploma|qualification\\w*|training)"
        + "|(not|never|wasn't|isn't) (actually |formally |officially )?(certified|licensed|qualified|accredited)"
        + "|uncertified|unlicensed|unqualified)\\b", Pattern.CASE_INSENSITIVE);
    /** 거짓인 주장의 실제 내용이 주장을 오히려 확인해 주는 표현. */
    private static final Pattern CONFIRMS = Pattern.compile("100%|사실이다|맞다");
    private static final Pattern CONFIRMS_EN = Pattern.compile(
        "100%|\\b(is true|it's true|all true|really did|is accurate)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MARKUP = Pattern.compile("[{}\\[\\]<>*#_`|]");
    private static final Pattern NUMBERING = Pattern.compile("^\\d+\\s*[.)]\\s*");
    /** 보고서 문장 앞에 모델이 붙이는 시점 표시. 시점은 Java가 붙인다. "12개월간", "3개월 동안"처럼 기간을 말하는 첫머리는 떼지 않는다. */
    static final Pattern WHEN = Pattern.compile(
        "^(?:입사\\s*)?(?:\\d+\\s*(?:주|개월|달|일)\\s*(?:차|째|뒤|후)?|D\\s*\\+\\s*\\d+)(?:\\s*(?:에는|에|[:：,]))?(?![가-힣])(?!\\s*(?:동안|만에|만|간))\\s*");

    /**
     * 영어 보고서 문장 앞의 시점 표시("Week 1:", "After 3 months,", "D+30:"). 쌍점이나 쉼표가 뒤따를 때만 뗀다.
     * "For 3 months"처럼 기간을 말하는 첫머리는 떼지 않는다.
     */
    static final Pattern WHEN_EN = Pattern.compile(
        "^(?:(?:in |by |after |at )?(?:week|month|day) \\d+|d\\s*\\+\\s*\\d+|(?:in |after |within )?(?:the )?(?:first|1st) (?:week|month)"
        + "|(?:after |in |within )?\\d+ (?:weeks?|months?|days?)(?: in| later)?)\\s*[:,\\-]\\s*", Pattern.CASE_INSENSITIVE);

    /** 문장 앞의 시점 표시를 뗀다. 영어는 떼고 남은 첫 글자를 대문자로 올린다. */
    static String dropWhen(String text) {
        if (!Lang.en()) return WHEN.matcher(text).replaceFirst("");
        String t = WHEN_EN.matcher(text).replaceFirst("");
        return t.isEmpty() || t.equals(text) ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    /** 응답 형식. 진위는 Java가 정하므로 받지 않는다. 항목 순서가 생성 순서이므로 순서를 지킨다. */
    static final Map<String, Object> SCHEMA = schema(true);
    /** 영어판은 이름을 Java가 정하므로 name 항목이 없다. */
    static final Map<String, Object> SCHEMA_EN = schema(false);

    /** 지금 언어의 응답 형식. */
    static Map<String, Object> schemaNow() { return Lang.en() ? SCHEMA_EN : SCHEMA; }

    private static Map<String, Object> schema(boolean named) {
        var text = Map.of("type", "string");
        var three = Map.of("type", "array", "items", text, "minItems", 3, "maxItems", 3);
        var claimProps = new LinkedHashMap<String, Object>();
        claimProps.put("claim", text);
        claimProps.put("truth", text);
        claimProps.put("triggers", Map.of("type", "array", "items", text, "minItems", 3, "maxItems", 6));
        var claim = Map.of("type", "object", "properties", claimProps, "required", List.of("claim", "truth", "triggers"));
        var props = new LinkedHashMap<String, Object>();
        if (named) props.put("name", text);
        props.put("resume", three);
        props.put("claims", Map.of("type", "array", "items", claim, "minItems", 3, "maxItems", 3));
        props.put("tell", text);
        props.put("confess", text);
        props.put("hint", text);
        props.put("report", three);
        props.put("elsewhere", text);
        var schema = new LinkedHashMap<String, Object>();
        schema.put("type", "object");
        schema.put("properties", props);
        schema.put("required", List.copyOf(props.keySet()));
        return schema;
    }

    private static final String ITEMS = """
        항목:
        - name: 한국 이름 3글자. 진우, 도윤, 민준, 현우, 지훈처럼 흔한 이름은 피한다.
        - resume: 이력서 3줄. 첫 줄은 경력, 둘째 줄은 기술이나 자격, 셋째 줄은 그 사람다운 자기소개 한마디('성실'이라는 말은 쓰지 않는다). 줄마다 20자 이내.
        - claims: 이력서에 적힌 주장 3개를 위 진위 순서대로, 번호 없이. claim은 이력서의 표현을 그대로 짧게 쓴다.
          truth는 그 주장의 실제 내용을 기간·횟수·사람 수처럼 구체적으로, '~했다', '~이다'로 끝나는 한 문장으로 쓴다.
          거짓 주장: truth가 claim보다 훨씬 초라하거나 claim과 반대다.
        {거짓 주장 쓰는 법}
          사실 주장: truth가 claim이 맞다는 것을 보여 준다. 경험이 없다거나 미숙하다는 식으로 claim을 깎지 않는다.
        - triggers: 면접관이 그 주장을 캐물을 때 쓸 만한 단어 3–6개. 이력서에 적힌 단어를 하나 이상 넣는다.
        - tell: 숨긴 것을 건드렸을 때 눈에 보이는 몸짓 하나. 이 사람의 성격에 맞게 쓴다(움츠러드는 몸짓만 있는 것이 아니다). '~하면', '~할수록' 같은 조건 없이 그 순간의 행동만, 이름 없이 '~한다'로 끝나는 한 문장, 30자 이내. 예: 펜을 쥔 손에 힘이 들어간다. 의자에 등을 기대며 웃어 보인다.
        - confess: 끝내 털어놓을 때 하는 말. 변명 없이 존댓말 한두 문장.
        - hint: 숨기고 있는 것을 한 문장으로.
        - report: 이 사람을 뽑았다면 입사 1주, 4주, 3개월 뒤에 생길 일. 시점 표시 없이 문장만 3개, 각 35자 이내. 면접 장면이 아니라 일하는 모습을 '~했습니다'로 담담하게.
        - elsewhere: 이 사람을 뽑지 않았다면 90일 뒤 다른 곳에서의 근황 한 문장. 35자 이내, '~했습니다'로.
        """;

    /**
     * 부풀린 거짓 주장의 truth 쓰는 법. 항목 설명의 자리 표시 줄을 이 줄들로 바꾼다.
     * 자기소개 줄('정확하게 일합니다')은 평가하는 말이라 '구체적인 실제 내용'을 붙이면 모델이 칭찬하는 문장을 쓰기 쉽다.
     * 숨은 적임자의 거짓 주장은 일부러 낮춰 쓴 것이라 넣지 않는다.
     */
    private static final String FALSE_MARK = "{거짓 주장 쓰는 법}\n", FALSE_MARK_EN = "{how to write false claims}\n";
    private static final String FALSE_CLAIMS = """
            - 자기소개처럼 성격·태도를 말하는 claim이 거짓이면, truth는 그 말과 반대로 행동한 지난 일 하나다. 정확하다고 했으면 틀린 일, 원칙을 지킨다고 했으면 어긴 일, 침착하다고 했으면 당황한 일이다. 폭력이나 범죄가 아니라 일터에서 있을 법한 일로 쓴다. 예: '꼼꼼하게 확인합니다' → 지난 직장에서 마감 점검을 두 번 건너뛰어 경고를 받았다.
            - 자격·면허 claim이 거짓이면, truth는 그 자격이 없거나, 과정을 마치지 못했거나, 이름만 비슷한 더 낮은 것이다.
            - claim을 행동으로 다시 풀어 쓰거나 칭찬하는 문장('성공적으로', '꾸준히', '정확하게 해냈다')은 거짓 주장의 truth가 아니다. truth만 읽어도 claim이 부풀려졌다는 것을 알 수 있어야 한다.
        """;
    private static final String FALSE_CLAIMS_EN = """
            - If a false claim is about personality or attitude (like the self-introduction line), truth is one past incident where they did the opposite: a mistake if they claim precision, a broken rule if they claim rules, losing their head if they claim calm. Keep it a believable workplace slip, not violence or a crime. E.g. "I double-check everything" -> Skipped the closing checklist twice at the last job and got a written warning.
            - If a false certificate or license claim, truth says they don't hold it, never finished the course, or only have a lower one with a similar name.
            - Restating the claim as behavior or praising it ("successfully", "consistently", "accurately") is not the truth of a false claim. Reading the truth alone should show the claim was inflated.
        """;

    /** 항목 설명. 부풀린 거짓 주장이 있는 사람에게만 거짓 주장 쓰는 법을 넣는다. */
    static String items(Interviewee k) {
        boolean inflated = k.role() != Role.GEM && claimFlags(k).contains(true);
        return Lang.en() ? ITEMS_EN.replace(FALSE_MARK_EN, inflated ? FALSE_CLAIMS_EN : "")
                         : ITEMS.replace(FALSE_MARK, inflated ? FALSE_CLAIMS : "");
    }

    /** 영어판 항목 설명. 한국어판과 같은 항목·순서이고, 길이는 글자 수로 준다. */
    private static final String ITEMS_EN = """
        Fields:
        - resume: three resume lines. Line 1 is work history, line 2 skills or certificates, line 3 a short self-introduction in this person's own voice (don't use the word "hardworking"). Each line under 32 characters.
        - claims: the three claims written in the resume, in the true/false order above, without numbers. claim restates the resume wording briefly.
          truth is what is actually behind the claim, concrete (how long, how many times, how many people), one plain sentence.
          False claim: truth is far more modest than the claim, or the opposite of it.
        {how to write false claims}
          True claim: truth shows the claim holds. Don't undercut it by saying they lack experience or skill.
        - triggers: 3-6 lowercase words an interviewer might use when digging into that claim. Include at least one word that appears in the resume.
        - tell: one visible gesture when someone touches what they are hiding, fitting this person's personality (not only shrinking gestures). Only the action in that moment, with no "when..." or "the more...", no name, one sentence in the present tense, under 60 characters. E.g.: Grips the pen harder. Leans back in the chair and smiles.
        - confess: what they say when they finally come clean. One or two polite sentences, no excuses.
        - hint: what they are hiding, in one sentence.
        - report: if this person were hired, what happens 1 week, 4 weeks and 3 months in. Three sentences without time labels, each under 70 characters. Not the interview but them at work, told plainly in the past tense.
        - elsewhere: if this person were not hired, one sentence on where they are 90 days later. Under 70 characters, past tense.
        """;

    /** others 는 같은 면접의 다른 자리에 앉을 사람(모델이 쓴 사람 또는 표의 사람)과 직전 면접의 3인. 이름·경력·자기소개가 겹치지 않게 한다. */
    public static String prompt(Scenario s, Interviewee skeleton, List<Interviewee> others) {
        if (Lang.en()) return promptEn(s, skeleton, others);
        var trait = skeleton.trait();
        var b = new StringBuilder();
        b.append("면접 게임에 나올 지원자 한 명의 서류와 숨긴 사정을 씁니다. 실존 인물·회사·학교·상표 이름은 쓰지 않습니다.\n\n");
        b.append("[채용] ").append(s.org()).append(' ').append(s.role())
            .append(". 공고 요구 조건: ").append(String.join(", ", s.posting())).append('\n');
        b.append("[분위기] ").append(tone(s.tone())).append('\n');
        b.append("[역할] ").append(roleText(skeleton, s)).append('\n');
        b.append(ageText(skeleton)).append('\n');
        if (skeleton.minor())
            b.append("[나이를 속인 사정] ").append(AgeData.minorKind(skeleton)).append(". 이 사정으로 구체적인 사연을 지어 쓴다.\n");
        else
            b.append(switch (skeleton.role()) {
                    case GEM -> "[숨은 강점의 종류] ";
                    case TRAP -> "[거짓의 종류] ";
                    case BASE -> skeleton.truth().emotional() ? "[숨긴 사정의 종류] " : "[지원한 사정] ";
                })
                .append(BackstoryData.kind(skeleton)).append(". 이 방향으로 구체적인 사연을 지어 쓴다.\n");
        String career = BackstoryData.career(skeleton);
        if (!career.isEmpty()) b.append("[이전 일] ").append(career).append(". 이력서 첫 줄 경력은 이 분야에서 쓴다.\n");
        b.append("[성별] ").append(skeleton.gender().label()).append(". 이름과 서류를 이에 맞게 쓴다.\n");
        b.append("[성격] ").append(trait.label()).append(": ").append(trait.styleText()).append('\n');
        b.append("[이력서 주장 3개의 진위] ").append(verdicts(skeleton)).append('\n');
        if (!others.isEmpty()) {
            var list = others.stream()
                .map(o -> o.name() + "(" + o.resume().slot1Career() + " / " + o.resume().slot3Pitch() + ")").toList();
            b.append("[다른 지원자] ").append(String.join(", ", list))
                .append(". 이름, 경력, 자기소개 표현이 겹치지 않게 쓴다.\n");
        }
        b.append('\n').append(items(skeleton));
        return b.toString();
    }

    private static String promptEn(Scenario s, Interviewee skeleton, List<Interviewee> others) {
        var trait = skeleton.trait();
        var b = new StringBuilder();
        b.append("Write the papers and hidden circumstances of one applicant in an interview game. "
            + "Write in English. Don't use the names of real people, companies, schools or brands.\n\n");
        b.append("[Hiring] ").append(s.title()).append(". Requirements in the posting: ")
            .append(String.join(", ", s.posting())).append('\n');
        b.append("[Tone] ").append(tone(s.tone())).append('\n');
        b.append("[Role] ").append(roleText(skeleton, s)).append('\n');
        b.append(ageText(skeleton)).append('\n');
        if (skeleton.minor())
            b.append("[Why they lied about their age] ").append(AgeData.minorKind(skeleton))
                .append(". Build a concrete story from this.\n");
        else
            b.append(switch (skeleton.role()) {
                    case GEM -> "[Kind of hidden strength] ";
                    case TRAP -> "[Kind of lie] ";
                    case BASE -> skeleton.truth().emotional() ? "[Kind of hidden circumstance] " : "[Reason for applying] ";
                })
                .append(BackstoryData.kind(skeleton)).append(". Build a concrete story in this direction.\n");
        String career = BackstoryData.career(skeleton);
        if (!career.isEmpty()) b.append("[Previous work] ").append(career).append(". Write resume line 1 in this field.\n");
        b.append("[Name] ").append(skeleton.name()).append(" (").append(skeleton.gender().label())
            .append("). This name is fixed; write the papers to match.\n");
        b.append("[Personality] ").append(trait.label()).append(": ").append(trait.styleText()).append('\n');
        b.append("[True or false: the 3 resume claims] ").append(verdicts(skeleton)).append('\n');
        if (!others.isEmpty()) {
            var list = others.stream()
                .map(o -> o.name() + " (" + o.resume().slot1Career() + " / " + o.resume().slot3Pitch() + ")").toList();
            b.append("[Other applicants] ").append(String.join(", ", list))
                .append(". Don't overlap their work history or self-introduction wording.\n");
        }
        b.append('\n').append(items(skeleton));
        return b.toString();
    }

    static String tone(Tone tone) {
        if (Lang.en())
            return tone == Tone.MUNDANE
                ? "An ordinary workplace. Write the report like an HR record."
                : "A secret agency that isn't what it looks like. Write the report as dry as a classified audit log.";
        return tone == Tone.MUNDANE
            ? "평범한 일터다. 보고서는 인사 기록처럼 쓴다."
            : "겉보기와 다른 비밀 기관이다. 보고서는 기밀 감사 기록처럼 건조하게 쓴다.";
    }

    /** 나이 줄. 나이는 Java가 정한다. 미성년자는 이력서 나이와 실제 나이, 속인 방법을 정해 주고, 나이 주장은 Java가 붙인다. */
    static String ageText(Interviewee k) {
        if (Lang.en()) {
            if (k.minor())
                return "[Age] Actually a " + k.realAge() + "-year-old high school student, but says " + k.age()
                    + " on the resume and in the interview. How: " + AgeData.way(k.truth().stolenId(), k.gender())
                    + ". The age claim is added separately, so don't put it in claims. Write each claim's truth as no more than "
                    + "a short part-time job a " + k.realAge() + "-year-old could have had. Don't write legal consequences such as "
                    + "fines or punishment in report.";
            return "[Age] " + k.age() + ". Fit the work history and story to this age."
                + (k.age() >= AgeData.ELDER_MIN ? " Never make age a joke." : "");
        }
        if (k.minor())
            return "[나이] 실제로는 " + k.realAge() + "세 고등학생인데, 이력서와 면접에서는 " + k.age() + "세라고 속인다. "
                + "속인 방법: " + AgeData.way(k.truth().stolenId(), k.gender()) + ". 나이 주장은 따로 붙이므로 claims에 넣지 않는다. "
                + "주장의 truth는 " + k.realAge() + "세가 해 봤을 만한 짧은 아르바이트 정도로 쓴다. report에는 벌금·처벌 같은 법의 결과를 쓰지 않는다.";
        return "[나이] " + k.age() + "세. 이력서 경력과 사연을 이 나이에 맞게 쓴다."
            + (k.age() >= AgeData.ELDER_MIN ? " 나이를 웃음거리로 쓰지 않는다." : "");
    }

    /** 역할 설명. 조사가 받침에 따라 바뀌지 않도록 진짜 필요는 괄호 안에 넣는다. */
    static String roleText(Interviewee k, Scenario s) {
        if (Lang.en()) return roleTextEn(k, s);
        String need = "이 자리에 진짜 필요한 조건(" + s.realNeedText() + ", 공고에는 없음)";
        if (k.minor())
            return "부풀린 이력. 실제로는 미성년자인데 나이를 속이고 지원했다. 나쁜 사람은 아니지만, 뽑으면 나이가 드러나 일터가 법 문제를 겪는다.";
        return switch (k.role()) {
            case TRAP -> "부풀린 이력. 이력서는 이 자리에 딱 맞아 보이지만 주장이 거짓이다. 숨긴 결함이 " + need
                + "을 정면으로 배신해서, 뽑으면 바로 그 부분에서 일이 터진다.";
            case GEM -> "숨은 적임자. 이력서는 초라하거나 이 자리와 엉뚱해 보인다. 하지만 캐물으면 " + need
                + "에 꼭 맞는 사람이라는 게 드러난다. 사실 주장의 truth는 이력서 표현보다 훨씬 대단한 실제 내용이다."
                + " 그 강점은 캐물어야 나온다. 본인은 그게 대단한 줄 모른다."
                + (k.truth().liarCount() > 0 ? " 거짓 주장은 과한 경력이나 진짜 지원 이유를 감추려고 낮춰 쓴 것이다." : "");
            case BASE -> k.truth().emotional()
                ? "무난한 지원자. 돈이나 가족 사정으로 절박해서 아무 데나 지원했다. 거짓 주장은 그 사정을 감추려고 쓴 것이다. 나쁜 사람은 아니다."
                : "무난한 지원자. 평범하고 정직하다. 주장은 모두 사실이고 truth는 이력서 그대로의 평범한 내용이다. "
                    + "이 자리에 특별히 맞지도 크게 어긋나지도 않는다. 숨기는 것은 거의 없다(있다면 사소한 개인 사정).";
        };
    }

    private static String roleTextEn(Interviewee k, Scenario s) {
        String need = "what this job really needs (" + s.realNeedText() + ", not in the posting)";
        if (k.minor())
            return "Inflated resume. Actually a minor who lied about their age to apply. Not a bad person, but if hired, "
                + "the age comes out and the workplace runs into legal trouble.";
        return switch (k.role()) {
            case TRAP -> "Inflated resume. The resume looks like a perfect fit, but the claims are false. A hidden flaw betrays "
                + need + " head-on, so if hired, things go wrong exactly there.";
            case GEM -> "Hidden fit. The resume looks thin or oddly off for this job. But questioning shows someone who fits "
                + need + " exactly. The truth of each true claim is far more impressive than the resume wording."
                + " The strength only comes out under questioning. They don't realize it is anything special."
                + (k.truth().liarCount() > 0 ? " The false claims understate things, to hide too much experience or the real reason for applying." : "");
            case BASE -> k.truth().emotional()
                ? "Ordinary applicant. Desperate for money or because of family, and applying anywhere. The false claims are "
                    + "there to hide that situation. Not a bad person."
                : "Ordinary applicant. Plain and honest. Every claim is true, and each truth is as ordinary as the resume says. "
                    + "Neither a special fit nor a bad one for this job. Hides almost nothing (at most a small personal matter).";
        };
    }

    static String verdicts(Interviewee k) {
        var flags = claimFlags(k);
        var parts = new ArrayList<String>();
        for (int i = 0; i < flags.size(); i++)
            parts.add(Lang.en() ? (i + 1) + " " + (flags.get(i) ? "false" : "true")
                                : (i + 1) + "번 " + (flags.get(i) ? "거짓" : "사실"));
        return String.join(", ", parts);
    }

    /** 모델이 쓰는 이력서 주장 3개의 진위(true = 거짓). 미성년자의 첫 주장(나이)은 Java가 따로 붙이므로 뺀다. */
    static List<Boolean> claimFlags(Interviewee k) {
        var probes = k.truth().probes();
        return probes.subList(k.minor() ? 1 : 0, probes.size()).stream().map(Probe::liar).toList();
    }

    /** 응답을 지원자로 바꾼다. 못 쓰면 empty. */
    public static Optional<Interviewee> parse(String raw, Scenario s, Interviewee skeleton, List<Interviewee> others) {
        try {
            return Optional.of(build(raw, s, skeleton, others));
        } catch (Reject e) {
            return Optional.empty();
        }
    }

    static Interviewee build(String raw, Scenario s, Interviewee skeleton, List<Interviewee> others) throws Reject {
        Map<?, ?> m;
        try {
            m = Json.object(raw == null ? "" : raw.strip());
        } catch (IOException e) {
            throw new Reject("JSON 아님");
        }

        // 영어판 이름은 Java가 여러 배경의 영어권 이름 표에서 정한다(뼈대의 이름). 모델에게 맡기면 판타지풍 이름으로 쏠린다.
        String name = Lang.en() ? skeleton.name()
            : m.get("name") instanceof String n ? n.replaceAll("\\s+", "") : "";
        if (!NamePool.allowed(name)) throw new Reject("이름 " + name);
        if (!Lang.en())
            for (var o : others)
                if (NamePool.given(o.name()).equals(NamePool.given(name))) throw new Reject("이름 겹침 " + name + "/" + o.name());
        // 나이는 Java가 정한 뼈대의 나이다(미성년자는 이력서에 적힌 나이).
        int age = skeleton.age();

        var lines = strings(m.get("resume"));
        if (lines.size() != 3) throw new Reject("이력서 줄 수 " + lines.size());
        int resumeMax = max(RESUME_MAX, RESUME_MAX_EN);
        String r1 = need(text(lines.get(0), resumeMax), "이력서 1"), r2 = need(text(lines.get(1), resumeMax), "이력서 2"),
            r3 = need(text(lines.get(2), resumeMax), "이력서 3");
        for (var o : others)
            if (o.resume().slot1Career().equals(r1)) throw new Reject("경력 겹침 " + r1);
        var resume = new Resume("GEN", r1, r2, "\"" + r3 + "\"", age, age);

        var flags = claimFlags(skeleton);
        var claims = m.get("claims") instanceof List<?> l ? l : List.of();
        if (claims.size() != flags.size()) throw new Reject("주장 수 " + claims.size());
        var probes = new ArrayList<Probe>();
        // 미성년자의 나이 주장은 Java가 맨 앞에 붙인다. 손잡이는 이력서가 아니라 화면의 이름 옆 나이다.
        if (skeleton.minor()) probes.add(AgeData.ageProbe(age, skeleton.realAge(), skeleton.truth().stolenId(), skeleton.gender()));
        for (int i = 0; i < claims.size(); i++) {
            if (!(claims.get(i) instanceof Map<?, ?> c)) throw new Reject("주장 형식");
            String claim = need(text(unnumber(c.get("claim")), max(CLAIM_MAX, CLAIM_MAX_EN)), "주장 " + (i + 1));
            String truth = need(text(unnumber(c.get("truth")), max(TRUTH_MAX, TRUTH_MAX_EN)), "사실 " + (i + 1)).replaceAll("\\.+$", "");
            boolean liar = flags.get(i);
            if (!liar && (Lang.en() ? DENIES_EN : DENIES).matcher(truth).find())
                throw new Reject("사실인 주장을 부정함: " + claim + " -> " + truth);
            if (liar && (Lang.en() ? CONFIRMS_EN : CONFIRMS).matcher(truth).find())
                throw new Reject("거짓인 주장을 확인함: " + claim + " -> " + truth);
            var words = triggers(c.get("triggers"), claim, resume);
            // 거짓 주장은 이력서에 손잡이(질문 단어)가 있어야 한다. 없으면 운으로만 찌를 수 있다.
            if (liar && words.stream().noneMatch(resume::mentions)) throw new Reject("이력서에 없는 주장 " + claim);
            if (words.size() < 2) throw new Reject("질문 단어 부족 " + claim);
            probes.add(new Probe(claim, truth, liar, words, claim));
        }

        String tell = need(text(m.get("tell"), max(TELL_MAX, TELL_MAX_EN)), "몸짓");
        tell = present(tell);
        String confess = m.get("confess") instanceof String c ? ReplyParser.clean(c) : null;
        confess = need(confess == null ? null : text(confess, max(CONFESS_MAX, CONFESS_MAX_EN)), "고백");
        String hint = need(text(m.get("hint"), max(HINT_MAX, HINT_MAX_EN)), "숨긴 것");

        // 보고서 문장은 따로 검사한다. 못 쓰면 비워 두고, 보고서가 역할별 공통 문장을 쓴다.
        var report = new ArrayList<String>();
        for (String r : strings(m.get("report"))) {
            String t = text(dropWhen(r.strip()), max(REPORT_MAX, REPORT_MAX_EN));
            if (t != null) report.add(t);
        }
        if (report.size() != 3) report.clear();
        String elsewhere = m.get("elsewhere") instanceof String e ? text(dropWhen(e.strip()), max(ELSEWHERE_MAX, ELSEWHERE_MAX_EN)) : null;

        var base = skeleton.truth();
        String id = HiddenTruth.GENERATED + skeleton.role().name()
            + (skeleton.role() == Role.BASE && base.emotional() ? "_DESPERATE" : "")
            + (base.minor() ? (base.stolenId() ? "_MINOR_ID" : "_MINOR") : "");
        var truth = new HiddenTruth(id, base.kind(), base.tags(), tell, probes, confess, hint, List.of(),
            report, elsewhere == null ? "" : elsewhere);
        return new Interviewee(skeleton.code(), name, age, skeleton.gender(), resume, skeleton.trait(), truth, skeleton.quirkOrNull(),
            skeleton.role(), skeleton.realAge());
    }

    /** 몸짓 앞에 모델이 붙이는 조건절("…질문을 받으면", "…질문이 깊어질수록"). 화면에는 그 순간의 몸짓만 지문으로 나간다. */
    private static final Pattern CONDITION = Pattern.compile(
        "^[^.]*?(?:질문|묻|물으|말|이야기|얘기|화제|대해|관해|관련|언급)[^.]*?(?:면|수록|때마다|때면|때는|때)\\s*,?\\s+");

    /** 영어 몸짓의 조건절: 앞("When asked about the gap, ...")이나 뒤("... whenever the gap comes up."). */
    private static final Pattern CONDITION_EN_LEAD = Pattern.compile(
        "^(?:when|whenever|if|as soon as|each time|every time|the more)\\b[^,]*,\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONDITION_EN_TAIL = Pattern.compile(
        "\\s*,?\\s+(?:when|whenever|if|as soon as|each time|every time)\\b[^.]*(\\.?)$", Pattern.CASE_INSENSITIVE);

    /** 조건절을 떼고 몸짓만 남긴다. 떼고 나서 너무 짧으면 그대로 둔다. */
    public static String present(String tell) {
        if (Lang.en()) {
            String t = CONDITION_EN_LEAD.matcher(tell).replaceFirst("");
            t = CONDITION_EN_TAIL.matcher(t).replaceFirst(".");
            t = t.strip();
            if (t.length() < 12) return tell;
            return Character.toUpperCase(t.charAt(0)) + t.substring(1);
        }
        var m = CONDITION.matcher(tell);
        if (!m.find()) return tell;
        String rest = tell.substring(m.end()).strip();
        return rest.codePointCount(0, rest.length()) >= 8 ? rest : tell;
    }

    private static String need(String value, String what) throws Reject {
        if (value == null) throw new Reject(what + " 못 씀");
        return value;
    }

    private static Object unnumber(Object o) {
        return o instanceof String s ? NUMBERING.matcher(s.strip()).replaceFirst("") : o;
    }

    private static List<String> strings(Object o) {
        var out = new ArrayList<String>();
        if (o instanceof List<?> l) for (Object x : l) if (x instanceof String s) out.add(s);
        return out;
    }

    /** 화면과 프롬프트에 그대로 들어갈 한 줄(지금 언어). 비었거나 길거나 외국 문자·마크다운이 섞이면 null. */
    static String text(Object o, int max) {
        if (!(o instanceof String raw)) return null;
        String s = raw.replace('前', '전').replaceAll("[\\r\\n\\t]+", " ").replaceAll("\\s+", " ").strip();
        s = s.replaceAll("^[\"'“”‘’「」]+|[\"'“”‘’「」]+$", "").strip();
        if (Lang.en()) s = s.replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"')
            .replace("…", "...").replace('—', '-').replace('–', '-');
        if (s.isEmpty() || s.codePointCount(0, s.length()) > max) return null;
        if (ReplyParser.foreign(s) || MARKUP.matcher(s).find() || !ReplyParser.written(s)) return null;
        return s;
    }

    /** 주장과 상관없는 면접 질문에도 흔히 들어가는 말. 질문 단어로 쓰면 "자기소개 해 주세요"가 '자기 통제력' 주장을 찌른다. */
    static final List<String> GENERIC = Lang.list(List.of(
        "자기", "소개", "자기소개", "본인", "지원", "경험", "생각", "가장", "중요", "마지막", "말씀", "질문", "이유", "가능",
        "하고", "있는", "있게"),
        List.of("the", "and", "for", "with", "from", "into", "over", "about", "your", "you", "yourself", "tell", "me",
            "experience", "work", "worked", "working", "job", "jobs", "years", "year", "months", "think", "most",
            "important", "last", "question", "reason", "able", "can", "have", "has", "had", "did", "was", "were",
            "this", "that", "they", "them", "role", "team", "skills", "skill", "good", "great", "really", "very"));

    /** 질문 단어의 최소 길이. 한글은 두 글자, 영어는 세 글자(한두 글자 영어 낱말은 아무 문장에나 들어간다). */
    private static int minTrigger() { return Lang.en() ? 3 : 2; }

    /**
     * 모델이 준 질문 단어에, 주장 속 단어 중 이력서에 그대로 있는 것을 더한다.
     * 한 글자 말, '어떤' 같은 의문사, 아무 질문에나 들어가는 말(GENERIC)은 뺀다.
     */
    public static List<String> triggers(Object raw, String claim, Resume resume) {
        var out = new LinkedHashSet<String>();
        boolean en = Lang.en();
        for (String w : strings(raw)) {
            String t = en ? w.strip().toLowerCase(java.util.Locale.ROOT) : w.strip();
            if (t.codePointCount(0, t.length()) >= minTrigger() && t.length() <= max(TRIGGER_MAX, TRIGGER_MAX_EN)
                && !MoveWords.PROBE.contains(t) && !GENERIC.contains(t) && !ReplyParser.foreign(t) && !MARKUP.matcher(t).find()
                && (!en || ReplyParser.written(t))) out.add(t);
        }
        if (en) {
            for (String token : claim.toLowerCase(java.util.Locale.ROOT).split("[^a-z0-9+#'-]+")) {
                if (token.length() < minTrigger() || MoveWords.PROBE.contains(token) || GENERIC.contains(token)) continue;
                if (resume.mentions(token)) out.add(token);
            }
            return List.copyOf(out);
        }
        for (String token : claim.split("[\\s,.·()]+")) {
            if (token.length() < 2 || MoveWords.PROBE.contains(token) || GENERIC.contains(token)) continue;
            if (resume.mentions(token)) out.add(token);
            else if (token.length() >= 3 && resume.mentions(token.substring(0, token.length() - 1)))
                out.add(token.substring(0, token.length() - 1));   // 조사 한 글자를 뗀 말
        }
        return List.copyOf(out);
    }
}
