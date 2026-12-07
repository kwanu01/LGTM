package data;

import java.util.List;
import java.util.regex.Pattern;
import model.Lang;

/**
 * 발화 유형별 어휘 (문서 03 §3-4). 시연 중에 단어를 더하려면 이 파일만 고친다.
 * 판정 우선순위는 BLUFF > PRESSURE > PROBE > BAIT > IDLE.
 */
public final class MoveWords {
    private MoveWords() {}

    /** 없는 정보를 있는 척하는 말. '아까' 단독은 일반 질문에도 흔해서 뺐다. */
    public static final List<String> BLUFF = Lang.list(List.of(
        "앞 지원자", "앞의 지원자", "앞사람", "앞 사람", "다른 지원자", "아까 그분", "아까 나간",
        "기록에", "기록상", "확인했는데", "확인해 봤는데", "확인해봤는데", "알고 있는데", "알고 있습니다",
        "다 알고", "들었는데", "들었어요", "제보", "평판 조회", "레퍼런스", "전 직장에 연락", "전 직장에서 연락",
        "서류에 나와", "조회해 보니", "조회해보니"),
        List.of("the last applicant", "the previous applicant", "the other applicant", "the one before you",
            "the person before you", "our records", "the records show", "your records", "i checked", "we checked",
            "i already know", "we already know", "i know what", "we know what", "i heard", "we heard", "someone told",
            "a tip", "reference check", "your references", "background check", "called your", "spoke to your",
            "talked to your", "your old boss", "your former boss", "your former employer", "we looked you up",
            "i looked you up", "your file says"));

    public static final List<String> PRESSURE = Lang.list(List.of(
        "거짓말", "말이 안", "다시 말", "증명해", "증명하", "증명할", "증명 못", "모순", "앞뒤가", "소명",
        "사실대로", "똑바로", "핑계", "변명", "이상한데", "말이 다르", "다르게 말", "안 맞잖", "믿을 수",
        "못 믿", "솔직하게 말", "숨기", "속이"),
        List.of("lie", "lies", "lied", "lying", "liar", "doesn't add up", "does not add up", "doesn't make sense",
            "does not make sense", "makes no sense", "say that again", "prove", "proof", "contradict", "inconsistent",
            "tell the truth", "the truth", "be honest", "straight answer", "excuses", "that's odd", "that's weird",
            "something different", "not what you said", "doesn't match", "don't match", "don't believe",
            "do not believe", "hard to believe", "can't trust", "hiding", "hide something", "cover up", "covering",
            "made that up", "making this up", "making that up"));

    /** 사실 단위로 묻는 표지. 숫자 포함도 PROBE 후보다. 영어의 'how'는 'how many'처럼 묶어서만 받는다(공감하는 말과 겹친다). */
    public static final List<String> PROBE = Lang.list(List.of(
        "몇", "언제", "어디", "얼마", "이름", "어느", "무슨", "무엇", "뭐였", "뭘", "어떻게", "어떤", "누구"),
        List.of("how many", "how much", "how long", "how often", "how big", "how far", "how exactly", "how did you",
            "how do you", "how would you", "when", "where", "which", "what", "who", "whose", "name"));

    /**
     * 영어에서 PROBE 보다 먼저 보는 공감의 말. "How did you feel?"는 'how did you'가 들어 있어도 유도·공감이다.
     * 한국어는 비어 있다(한국어 공감 표현은 PROBE 어휘와 겹치지 않는다).
     */
    public static final List<String> BAIT_FIRST = Lang.list(List.of(),
        List.of("how did you feel", "how did that feel", "how did it feel", "how was it", "how was that",
            "what was it like", "how are you feeling", "how are you doing", "how have you been"));

    public static final List<String> BAIT = Lang.list(List.of(
        "힘드셨", "힘들었", "힘드시", "괜찮", "천천히", "어땠", "기분", "왜 그랬", "고생", "편하게", "긴장하지",
        "이해해요", "이해합니다", "충분히", "잘하셨", "대단", "걱정 마", "걱정하지", "편히"),
        List.of("must have been hard", "must've been hard", "must have been tough", "must've been tough",
            "sounds hard", "sounds tough", "that's okay", "that's ok", "it's okay", "it's ok", "take your time",
            "no rush", "relax", "nervous", "feel", "feeling", "why did you", "you went through", "i understand",
            "i get it", "makes sense", "fair enough", "well done", "good job", "impressive", "amazing",
            "don't worry", "no worries", "comfortable", "at ease"));

    /**
     * 화면에 번호를 붙여 보이는 이력서 줄을 번호로 가리키는 말. "첫 줄", "두 번째 항목", "이력서 세 번째", "마지막 줄".
     * '두 번째 직장', '마지막으로', '몇 번째'처럼 줄을 가리키지 않는 말은 걸리지 않게, 줄·항목·칸이 뒤에 오거나
     * 이력서라는 말과 함께 쓴 서수만 받는다.
     */
    public static final Pattern RESUME_LINE = Pattern.compile(
        "(첫|첫째|첫 ?번째|두 ?번째|둘째|세 ?번째|셋째|마지막|[123] ?번째|[123] ?번|[123]) ?(줄|항목|칸)");
    public static final Pattern RESUME_ORDINAL = Pattern.compile("(첫 ?번째|첫째|두 ?번째|둘째|세 ?번째|셋째|[123] ?번째)");
    /**
     * 영어: "first line", "the second item", "last entry", "line 2", "item three". '이력서'와 함께 쓴 서수는 RESUME_ORDINAL_EN.
     * "the bottom line"(요점), "at some point 2"처럼 줄을 가리키지 않는 말은 받지 않는다.
     */
    public static final Pattern RESUME_LINE_EN = Pattern.compile(
        "\\b(?:(first|1st|second|2nd|third|3rd|last)\\s+(?:line|item|entry|bullet)"
        + "|(?:line|item|entry|bullet)\\s+(?:#\\s*|no\\.?\\s*)?(1|2|3|one|two|three))\\b");
    public static final Pattern RESUME_ORDINAL_EN = Pattern.compile("\\b(first|1st|second|2nd|third|3rd)\\b");

    /** 면접을 끝내는 말. '다음 분기'는 걸리지 않게 한다. 영어는 "Thank you for your time"(타이틀 도움말) 등. */
    public static final Lang.Rx END = Lang.pattern(Pattern.compile(
        "수고하셨|수고 많으셨|오늘은 여기까지|여기까지 하겠|여기까지 할게|다음 분(?!기)|면접 종료|면접을 마치|면접 마치|나가셔도|들어가셔도|나가세요|나가 주세요|나가주세요|나가 보세요|나가보세요|그만하죠|그만 하죠|그만합시다|그만 합시다"),
        Pattern.compile("\\b(thank you for your time|thanks for your time|thank you for coming( in)?|thanks for coming( in)?"
            + "|that's all for today|that is all for today|that's all i have|that's it for today|we're done here"
            + "|we are done here|we'll be in touch|we will be in touch|you can go now|you may go now|you can leave"
            + "|you may leave|you're free to go|you are free to go|the interview is over|end the interview"
            + "|let's stop here|let's wrap up|let's wrap it up|we'll stop here|next applicant|next candidate"
            + "|send in the next)\\b"));

    /** 선발 확정. */
    public static final Lang.Rx YES = Lang.pattern(
        Pattern.compile("^(y|yes|ㅇ|ㅇㅇ|응|네|예|넵|확정|좋아|좋습니다|그래).*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("^(y|yes|yeah|yep|sure|ok|okay|confirm|hire).*", Pattern.CASE_INSENSITIVE));
    public static final Lang.Rx NO = Lang.pattern(
        Pattern.compile("^(n|no|ㄴ|아니|취소|다시).*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("^(n|no|nope|cancel|back|wait).*", Pattern.CASE_INSENSITIVE));
}
