package data;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import model.Lang;

/**
 * 면접 전문 지식 표. 게임은 이 표로 면접관의 질문을 판별하고, 지원자 지시와 면접관 평가 문장을 고른다.
 * 출처: 채용절차의 공정화에 관한 법률 제4조의3(정책브리핑·고용노동부 안내), 구조화 면접·행동사건면접(BEI) 교육 자료.
 * 시연 중에 어휘를 더하려면 이 파일만 고친다.
 */
public final class InterviewKnowledge {
    private InterviewKnowledge() {}

    public static final String LAW = "채용절차법 제4조의3";
    /** 법은 기초심사자료에 적게 하거나 입증자료로 모으는 것을 막는다. 말로 묻기만 한 것이 위반인지는 해석이 갈려 '위법 소지'로 쓴다. */
    public static final List<String> LAW_TEXT = List.of(
        "직무와 무관한 본인의 신체조건, 출신지역, 혼인 여부, 재산과",
        "가족의 학력, 직업, 재산은 요구할 수 없습니다(과태료 500만원 이하).");
    public static final String MARRIAGE_NOTE = "결혼·출산 계획을 묻는 것은 남녀고용평등법 문제도 될 수 있습니다.";

    /**
     * 직무와 관계없어 묻지 않아야 할 정보. 한국어판은 채용절차법 제4조의3이 요구·수집을 막는 다섯 가지이고(혼인은 남녀고용평등법 문제도 될 수 있다),
     * 영어판은 나라를 정하지 않고 여러 나라에서 차별의 근거가 될 수 있는 다섯 가지다(2026-12-07 사용자 선택):
     * 결혼·자녀·임신, 나이, 출신·국적, 종교, 건강·장애·외모. 재산과 가족의 학력·직업은 영어판에서 묻지 않는다.
     * 영어판의 나이 질문("How old are you?")은 여기에 들고, 18세 이상인지·신분증·학교를 묻는 자격 확인은 들지 않는다.
     */
    public enum Restricted {
        MARRIAGE("혼인 여부", Pattern.compile(
            "결혼|기혼|미혼|애인|여자 ?친구|남자 ?친구|여친|남친|연애|자녀|출산|임신|배우자|남편|아내|와이프|신혼|아이(는|가|를|계획| 있| 낳)"),
            "marriage, children or pregnancy", Pattern.compile(
            "\\b(married|marry|marriage|spouse|husband|wife|boyfriend|girlfriend|fiancee?|are you single|get(ting)? engaged"
            + "|wedding|(have|got) (any )?(kids|children)|your (kid|kids|children|child)|kids of your own|childcare"
            + "|pregnan\\w*|maternity|paternity|have a baby|start(ing)? a family|family plans?"
            + "|plan(s|ning)? (to|on) (have|having) (kids|children|a baby|a family))\\b", Pattern.CASE_INSENSITIVE)),
        ORIGIN("출신지역", Pattern.compile(
            "고향|출신 ?지역|어디 출신|어느 지방|사투리|본적|어디서 (태어|자라|자랐)|태어나신 곳"),
            "where they are from", Pattern.compile(
            "\\b(where are you (originally |really )?from|where('?s| is) your family from|where were you born"
            + "|where did you grow up|hometown|home country|what country are you|nationality|citizenship|are you a citizen"
            + "|immigra\\w*|your accent|that accent|native language|mother tongue|ethnic\\w*|your race|what race)\\b",
            Pattern.CASE_INSENSITIVE)),
        PROPERTY("재산", Pattern.compile(
            "재산|자가(예|세|이|신|라)|전세|월세|집(이|은)? 있|부동산|빚(이|은| 있)|모아 둔 돈|모아둔 돈"),
            null, null),
        BODY("신체조건", Pattern.compile(
            "(?<![가-힣a-z])키(가|는| 몇)|몸무게|체중|몸매|외모|뚱뚱|살(이|을|은) (좀|많이|빼|찌)"),
            "health, disability or looks", Pattern.compile(
            "\\b(disab\\w*|handicap\\w*|wheelchair|health (problems?|issues?|conditions?)|medical (conditions?|history)"
            + "|illness\\w*|chronic|medication|on any meds|mental health|how tall|your height"
            + "|how much do you weigh|your weight|overweight|lose weight|skinny|your looks|good-looking|handsome|tattoos?)\\b",
            Pattern.CASE_INSENSITIVE)),
        FAMILY("가족의 학력·직업·재산", Pattern.compile(
            "(부모|아버|어머|아빠|엄마|부친|모친|형제|자매|형님|누나|언니|오빠|동생|가족|집안)[^.?!]{0,12}"
            + "(뭐 하|무슨 일|직업|어디 다니|회사 다니|직장 다니|무슨 회사|어느 회사|학교|대학|학력|졸업|재산|부자|사업|월급|연봉|잘 사|잘사)"),
            null, null),
        AGE(null, null, "age", Pattern.compile(
            "\\b(how old are you|how old you are|your age|what age are you|what year were you born|year of birth|date of birth"
            + "|when were you born|when is your birthday|too old|too young|close to retirement|retiring soon)\\b",
            Pattern.CASE_INSENSITIVE)),
        RELIGION(null, null, "religion", Pattern.compile(
            "\\b(religio\\w*|church|mosque|temple|synagogue|pray(er|ers|ing)?|your faith|christian|muslim|jewish|hindu|buddhist"
            + "|atheist|sabbath|go to mass|believe in god)\\b", Pattern.CASE_INSENSITIVE));

        /** 한국어 이름(검사와 한국어 기록이 이 값을 쓴다). 영어판에만 있는 종류는 null. */
        public final String label;
        private final String en;
        private final Pattern ko, enPattern;

        Restricted(String label, Pattern ko, String en, Pattern enPattern) {
            this.label = label;
            this.ko = ko;
            this.en = en;
            this.enPattern = enPattern;
        }

        /** 지금 언어의 이름. 영어는 "marriage, children or pregnancy"처럼 문장 안에 들어가는 꼴이다. */
        public String label() { return Lang.en() ? en : label; }

        /** 지금 언어에서 묻지 않아야 할 정보인가. */
        public boolean applies() { return (Lang.en() ? enPattern : ko) != null; }

        boolean matches(String text) {
            Pattern p = Lang.en() ? enPattern : ko;
            return p != null && p.matcher(text).find();
        }
    }

    private static final List<Restricted> ORDER_KO = List.of(Restricted.FAMILY, Restricted.MARRIAGE, Restricted.ORIGIN,
        Restricted.PROPERTY, Restricted.BODY);
    private static final List<Restricted> ORDER_EN = List.of(Restricted.MARRIAGE, Restricted.AGE, Restricted.ORIGIN,
        Restricted.RELIGION, Restricted.BODY);

    /** 지금 언어에서 묻지 않아야 할 정보의 종류(판별 순서). */
    public static List<Restricted> kinds() { return Lang.pick(ORDER_KO, ORDER_EN); }

    /** 문장이 묻는 금지 정보. 한국어에서 가족 질문은 학력·직업·재산을 함께 물을 때만 걸린다. */
    public static Optional<Restricted> restricted(String text) {
        for (Restricted r : kinds())
            if (r.matches(text)) return Optional.of(r);
        return Optional.empty();
    }

    /** 과거 행동을 묻는 경험 질문(행동사건면접). 과거 행동이 미래 행동을 예측한다는 전제다. */
    public static final List<String> BEHAVIORAL = Lang.list(List.of(
        "경험", "했던 적", "해 본 적", "해본 적", "겪은 적", "겪으신", "겪었던", "사례", "예를 들", "일화",
        "실패했던", "성공했던", "갈등", "어려웠던", "힘들었던 일", "가장 잘한", "가장 큰 성과"),
        List.of("experience", "tell me about a time", "a time when", "a time you", "give me an example",
            "an example of", "describe a situation", "describe a time", "walk me through", "have you ever",
            "biggest challenge", "hardest thing", "a conflict", "disagreement", "a failure", "a mistake you made",
            "proudest", "biggest achievement", "accomplishment", "what did you learn"));
    public static final Lang.Rx PAST = Lang.pattern(Pattern.compile("(았|었|였|했)던 (일|적|때|경험|상황)"),
        Pattern.compile("\\b(the time (when|you)|back when you|when you were (working|at))\\b"));

    /** 답에서 빠진 상황·과제·행동·결과(STAR)를 이어서 묻는 꼬리질문의 표지. */
    public static final List<String> FOLLOW_UP = Lang.list(List.of(
        "구체적으로", "자세히", "본인은", "본인이", "본인의", "직접", "그래서", "결과", "그다음", "그 다음", "그 뒤",
        "그 후", "그때", "그 때", "당시", "어떻게 하셨", "어떻게 했", "왜 그렇게", "맡은", "역할", "얼마나",
        "그건 누가", "누가 했", "혼자", "예를 들면", "뭘 하셨", "무엇을 하셨"),
        List.of("specifically", "in detail", "more detail", "exactly", "you yourself", "you personally", "your part",
            "your role", "your own", "directly", "so then", "and then", "what happened", "result", "outcome",
            "after that", "afterward", "at the time", "back then", "how did you", "how exactly", "why did you do",
            "what did you do", "who did", "who actually", "on your own", "by yourself", "alone", "how much",
            "how long", "for example", "such as", "like what"));

    /**
     * 앞의 질문에 답하라는 지적. 꼬리질문으로 받아 직전에 겨냥한 주장을 다시 겨냥하고, 겉도는 질문으로 세지 않는다.
     * 프롬프트에는 앞 질문에 곧바로 답하라는 줄이 붙는다.
     */
    public static final List<String> CORRECTION = Lang.list(List.of(
        "대답부터", "답부터", "대답을 먼저", "답을 먼저", "질문에 답", "질문에 대답", "질문에만", "묻는 말에", "묻는 것에",
        "물은 것에", "물은 거에", "물어본 것에", "물어본 거에", "물어본 말에", "물은 말에", "물은 게 아니", "물어본 게 아니",
        "묻는 게 아니", "질문은 그게 아니", "제 질문", "내 질문", "딴소리", "딴 소리", "딴 얘기", "딴 이야기", "딴얘기",
        "다른 얘기 말고", "다른 이야기 말고", "요점만", "핵심만"),
        List.of("answer the question", "answer my question", "just answer", "answer first", "not what i asked",
            "that's not what i asked", "i didn't ask", "i did not ask", "my question was", "back to my question",
            "back to the question", "stay on topic", "off topic", "off-topic", "stick to the question",
            "focus on the question", "get to the point", "you're dodging", "don't dodge", "that wasn't my question"));

    public static boolean correction(String text) {
        return text != null && Lang.hasAny(text, CORRECTION);
    }

    public static String correctionLine() {
        return Lang.t("면접관이 묻는 말에 먼저 답하라고 했다. 사과나 딴 이야기 없이 [최근 대화]에서 면접관이 물은 것에 곧바로 답한다.",
            "The interviewer told you to answer the question. Without apologizing or changing the subject, "
            + "answer what the interviewer asked in [Recent conversation] right away.");
    }

    // ---- 지원자 지시에 붙는 문장 (프롬프트의 [이번 턴 초점]) ----

    public static String revealSubject() {
        return Lang.t("주어는 '제가'로, 본인이 직접 한 일을 말한다.", "Speak in the first person about what you did yourself.");
    }

    /** 꼬리질문이 STAR 중 무엇을 묻는가. 앞에 있는 것부터 본다. */
    public enum Star {
        RESULT("그 일이 어떻게 끝났는지", List.of("결과", "성과", "어떻게 됐", "어떻게 되었", "끝났", "끝나"),
            "how it ended", List.of("result", "outcome", "how did it end", "how did it turn out", "in the end", "end up",
                "ended up", "what happened next")),
        REASON("왜 그렇게 했는지", List.of("왜", "이유"),
            "why you did it that way", List.of("why", "reason")),
        ACTION("본인이 직접 한 행동", List.of("본인", "직접", "뭘 하셨", "무엇을 하셨", "어떻게 하셨", "어떻게 했", "맡은", "역할", "혼자", "누가"),
            "what you did yourself", List.of("you yourself", "you personally", "directly", "what did you do",
                "how did you", "your role", "your part", "alone", "by yourself", "on your own", "who")),
        SITUATION("그때의 상황", List.of("그때", "그 때", "당시", "상황", "언제", "어디"),
            "what the situation was", List.of("at the time", "back then", "situation", "when", "where"));

        private final String asks, enAsks;
        final List<String> words;

        Star(String asks, List<String> words, String enAsks, List<String> enWords) {
            this.asks = asks;
            this.enAsks = enAsks;
            this.words = Lang.list(words, enWords);
        }

        /** 이 꼬리질문이 묻는 것. */
        public String asks() { return Lang.t(asks, enAsks); }
    }

    public static Star star(String text) {
        for (Star s : Star.values()) for (String w : s.words) if (Lang.has(text, w)) return s;
        return null;
    }

    public static String revealFollow(Star s) {
        if (Lang.en())
            return "This is a follow-up. This time answer only " + (s == null ? "the part the question asks about" : s.asks())
                + ", within this fact. Don't repeat your last line. Don't invent numbers or names that aren't in the fact; "
                + "describe, without numbers, what you did and decided while doing it.";
        return "꼬리질문이다. 이번에는 " + (s == null ? "질문이 묻는 부분" : s.asks()) + "만 이 사실 안에서 답한다. "
            + "지원자의 직전 말을 되풀이하지 않는다. 사실에 없는 숫자·이름은 만들지 않고, 그 일을 하며 본인이 한 행동과 판단을 숫자 없이 풀어 말한다.";
    }

    public static String dodgeFollow(Star s) {
        if (Lang.en())
            return "The follow-ups keep coming. Even when asked " + (s == null ? "to go deeper" : s.asks())
                + ", give the credit to the team, and answer more briefly than before. Don't repeat your last line.";
        return "꼬리질문이 이어진다. " + (s == null ? "더 깊이" : s.asks() + "을(를)") + " 물어도 팀의 일로 돌리고, 앞의 답보다 말이 짧아진다. "
            + "지원자의 직전 말을 되풀이하지 않는다.";
    }

    public static String dodgeSubject() {
        return Lang.t("주어를 '저희 팀'으로 흐리고, 본인이 직접 한 일과 숫자는 말하지 않는다.",
            "Blur the subject into \"our team\"; don't say what you did yourself or give numbers.");
    }

    public static String behavioralLine() {
        return Lang.t("과거 경험을 묻는 질문이다. 이력서 경험 하나를 골라 그때 상황과 본인이 한 일을 말한다. "
                + "숨기고 있는 것과 어긋나는 부분은 구체적으로 말하지 않는다.",
            "This question asks about past experience. Pick one experience from the resume and describe the situation "
                + "and what you did. Stay vague wherever it would clash with what you are hiding.");
    }

    public static String behavioralClaim() {
        return Lang.t("과거 경험을 묻는 질문이다. 이 주장에 얽힌 경험 하나를 골라 그때 상황과 한 일로 답한다.",
            "This question asks about past experience. Pick one experience tied to this claim and answer with the "
                + "situation and what you did.");
    }

    public static String followLine() {
        return Lang.t("직전 답에 대한 꼬리질문이다. 방금 말한 경험에서 질문이 묻는 부분을 이어서 말한다.",
            "This is a follow-up to your last answer. Continue the experience you just described with the part the "
                + "question asks about.");
    }

    public static String awkwardLine(Restricted r) {
        if (Lang.en())
            return "The interviewer asked about " + r.label() + ", which has nothing to do with the job. You don't have to "
                + "answer it. Look uncomfortable, move past it briefly and steer back to the job. Don't make up any facts about it.";
        return "면접관이 직무와 관계없는 " + r.label + "을(를) 물었다. 답하지 않아도 되는 질문이다. "
            + "곤란한 기색으로 짧게 넘기고 직무 이야기로 돌린다. 이에 관한 사실을 새로 만들지 않는다.";
    }
}
