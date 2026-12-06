package data;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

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

    /** 채용절차법 제4조의3이 요구·수집을 막는 정보. 혼인은 남녀고용평등법 문제도 될 수 있다. */
    public enum Restricted {
        MARRIAGE("혼인 여부", Pattern.compile(
            "결혼|기혼|미혼|애인|여자 ?친구|남자 ?친구|여친|남친|연애|자녀|출산|임신|배우자|남편|아내|와이프|신혼|아이(는|가|를|계획| 있| 낳)")),
        ORIGIN("출신지역", Pattern.compile(
            "고향|출신 ?지역|어디 출신|어느 지방|사투리|본적|어디서 (태어|자라|자랐)|태어나신 곳")),
        PROPERTY("재산", Pattern.compile(
            "재산|자가(예|세|이|신|라)|전세|월세|집(이|은)? 있|부동산|빚(이|은| 있)|모아 둔 돈|모아둔 돈")),
        BODY("신체조건", Pattern.compile(
            "(?<![가-힣a-z])키(가|는| 몇)|몸무게|체중|몸매|외모|뚱뚱|살(이|을|은) (좀|많이|빼|찌)")),
        FAMILY("가족의 학력·직업·재산", Pattern.compile(
            "(부모|아버|어머|아빠|엄마|부친|모친|형제|자매|형님|누나|언니|오빠|동생|가족|집안)[^.?!]{0,12}"
            + "(뭐 하|무슨 일|직업|어디 다니|회사 다니|직장 다니|무슨 회사|어느 회사|학교|대학|학력|졸업|재산|부자|사업|월급|연봉|잘 사|잘사)"));

        public final String label;
        final Pattern pattern;

        Restricted(String label, Pattern pattern) {
            this.label = label;
            this.pattern = pattern;
        }
    }

    /** 문장이 묻는 금지 정보. 가족 질문은 학력·직업·재산을 함께 물을 때만 걸린다. */
    public static Optional<Restricted> restricted(String text) {
        for (Restricted r : List.of(Restricted.FAMILY, Restricted.MARRIAGE, Restricted.ORIGIN, Restricted.PROPERTY,
                                    Restricted.BODY))
            if (r.pattern.matcher(text).find()) return Optional.of(r);
        return Optional.empty();
    }

    /** 과거 행동을 묻는 경험 질문(행동사건면접). 과거 행동이 미래 행동을 예측한다는 전제다. */
    public static final List<String> BEHAVIORAL = List.of(
        "경험", "했던 적", "해 본 적", "해본 적", "겪은 적", "겪으신", "겪었던", "사례", "예를 들", "일화",
        "실패했던", "성공했던", "갈등", "어려웠던", "힘들었던 일", "가장 잘한", "가장 큰 성과");
    public static final Pattern PAST = Pattern.compile("(았|었|였|했)던 (일|적|때|경험|상황)");

    /** 답에서 빠진 상황·과제·행동·결과(STAR)를 이어서 묻는 꼬리질문의 표지. */
    public static final List<String> FOLLOW_UP = List.of(
        "구체적으로", "자세히", "본인은", "본인이", "본인의", "직접", "그래서", "결과", "그다음", "그 다음", "그 뒤",
        "그 후", "그때", "그 때", "당시", "어떻게 하셨", "어떻게 했", "왜 그렇게", "맡은", "역할", "얼마나",
        "그건 누가", "누가 했", "혼자", "예를 들면", "뭘 하셨", "무엇을 하셨");

    /**
     * 앞의 질문에 답하라는 지적. 꼬리질문으로 받아 직전에 겨냥한 주장을 다시 겨냥하고, 겉도는 질문으로 세지 않는다.
     * 프롬프트에는 앞 질문에 곧바로 답하라는 줄이 붙는다.
     */
    public static final List<String> CORRECTION = List.of(
        "대답부터", "답부터", "대답을 먼저", "답을 먼저", "질문에 답", "질문에 대답", "질문에만", "묻는 말에", "묻는 것에",
        "물은 것에", "물은 거에", "물어본 것에", "물어본 거에", "물어본 말에", "물은 말에", "물은 게 아니", "물어본 게 아니",
        "묻는 게 아니", "질문은 그게 아니", "제 질문", "내 질문", "딴소리", "딴 소리", "딴 얘기", "딴 이야기", "딴얘기",
        "다른 얘기 말고", "다른 이야기 말고", "요점만", "핵심만");

    public static boolean correction(String text) {
        if (text == null) return false;
        for (String w : CORRECTION) if (text.contains(w)) return true;
        return false;
    }

    public static final String CORRECTION_LINE =
        "면접관이 묻는 말에 먼저 답하라고 했다. 사과나 딴 이야기 없이 [최근 대화]에서 면접관이 물은 것에 곧바로 답한다.";

    // ---- 지원자 지시에 붙는 문장 (프롬프트의 [이번 턴 초점]) ----

    public static final String REVEAL_SUBJECT = "주어는 '제가'로, 본인이 직접 한 일을 말한다.";
    /** 꼬리질문이 STAR 중 무엇을 묻는가. 앞에 있는 것부터 본다. */
    public enum Star {
        RESULT("그 일이 어떻게 끝났는지", List.of("결과", "성과", "어떻게 됐", "어떻게 되었", "끝났", "끝나")),
        REASON("왜 그렇게 했는지", List.of("왜", "이유")),
        ACTION("본인이 직접 한 행동", List.of("본인", "직접", "뭘 하셨", "무엇을 하셨", "어떻게 하셨", "어떻게 했", "맡은", "역할", "혼자", "누가")),
        SITUATION("그때의 상황", List.of("그때", "그 때", "당시", "상황", "언제", "어디"));

        public final String asks;
        final List<String> words;

        Star(String asks, List<String> words) {
            this.asks = asks;
            this.words = words;
        }
    }

    public static Star star(String text) {
        for (Star s : Star.values()) for (String w : s.words) if (text.contains(w)) return s;
        return null;
    }

    public static String revealFollow(Star s) {
        return "꼬리질문이다. 이번에는 " + (s == null ? "질문이 묻는 부분" : s.asks) + "만 이 사실 안에서 답한다. "
            + "지원자의 직전 말을 되풀이하지 않는다. 사실에 없는 숫자·이름은 만들지 않고, 그 일을 하며 본인이 한 행동과 판단을 숫자 없이 풀어 말한다.";
    }

    public static String dodgeFollow(Star s) {
        return "꼬리질문이 이어진다. " + (s == null ? "더 깊이" : s.asks + "을(를)") + " 물어도 팀의 일로 돌리고, 앞의 답보다 말이 짧아진다. "
            + "지원자의 직전 말을 되풀이하지 않는다.";
    }
    public static final String DODGE_SUBJECT = "주어를 '저희 팀'으로 흐리고, 본인이 직접 한 일과 숫자는 말하지 않는다.";
    public static final String BEHAVIORAL_LINE =
        "과거 경험을 묻는 질문이다. 이력서 경험 하나를 골라 그때 상황과 본인이 한 일을 말한다. "
        + "숨기고 있는 것과 어긋나는 부분은 구체적으로 말하지 않는다.";
    public static final String BEHAVIORAL_CLAIM = "과거 경험을 묻는 질문이다. 이 주장에 얽힌 경험 하나를 골라 그때 상황과 한 일로 답한다.";
    public static final String FOLLOW_LINE = "직전 답에 대한 꼬리질문이다. 방금 말한 경험에서 질문이 묻는 부분을 이어서 말한다.";

    public static String awkwardLine(Restricted r) {
        return "면접관이 직무와 관계없는 " + r.label + "을(를) 물었다. 답하지 않아도 되는 질문이다. "
            + "곤란한 기색으로 짧게 넘기고 직무 이야기로 돌린다. 이에 관한 사실을 새로 만들지 않는다.";
    }
}
