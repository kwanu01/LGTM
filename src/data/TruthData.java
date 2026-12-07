package data;

import java.util.List;
import java.util.Map;
import java.util.Set;
import model.HiddenTruth;
import model.Lang;
import model.Probe;
import model.TruthKind;

/**
 * 숨은 진실 17종 (문서 02 §3의 15종과 나이를 속인 미성년자 2종). 각 진실은 주장과 어긋나지 않는 이력서 후보(resumeIds)를 갖는다.
 * liar=false 인 주장은 찌르면 진가가 드러나고, liar=true 인 주장은 찌르면 회피와 모순이 나온다.
 * 영어판의 같은 표는 TruthDataEn 에 있다(같은 id·순서·진위). ALL 은 읽을 때마다 지금 언어의 표를 보여 준다.
 */
public final class TruthData {
    private TruthData() {}

    private static Probe p(String claim, String truth, boolean liar, String... triggers) {
        return new Probe(claim, truth, liar, List.of(triggers), claim);
    }

    private static final List<HiddenTruth> KO = List.of(
        new HiddenTruth("C1_REAL_GENIUS", TruthKind.GEM, Set.of("SHIP_ALONE", "REPEAT", "NOT_COUNT", "NO_QUESTIONS"),
            "질문을 받으면 3초 멈췄다가 정확한 숫자로 답한다.",
            List.of(
                p("3년간 개인 프로젝트", "상용 오픈소스 2개를 혼자 유지하고 있고 사용자는 4만 명이다", false,
                    "개인 프로젝트", "프로젝트", "뭘 만들", "깃허브", "커밋", "사용자", "3년"),
                p("대학 중퇴", "학점이 아니라 등록금 때문에 그만뒀고 3학년까지 수료했다", false,
                    "왜 그만", "중퇴", "등록금", "학점", "대학"),
                p("리버싱", "남의 프로그램을 뜯어서 고쳐 쓴 적이 있고 지금도 잘 돈다", false,
                    "리버싱", "디버거", "어셈", "뜯어")),
            "그건… 제가 만든 게 아니라, 남의 걸 고친 겁니다. 근데 잘 돌아갑니다.",
            "실력은 진짜다. 상용 오픈소스 2개를 혼자 유지하지만 자랑하지 않고, 물은 것만 정확한 숫자로 답한다.",
            List.of("A3_MUTE")),
        new HiddenTruth("C2_AI_RESUME", TruthKind.DEFECT, Set.of(),
            "자기소개 문장만 유창하고, 그 뒤 어휘가 갑자기 딱딱해진다.",
            List.of(
                p("데이터 기반 의사결정 3년", "해당 경력은 없고 자소서 문장을 복사했다", true,
                    "3년", "어느 회사", "프로젝트 이름", "데이터", "의사결정"),
                p("SQLD 자격", "필기만 합격했고 실기는 본 적이 없다", true,
                    "SQLD", "자격", "시험", "실기", "필기"),
                p("자기소개 한 줄", "그 문장은 남의 자소서에서 가져왔다", true,
                    "그 문장", "무슨 뜻", "왜 그렇게", "자기소개", "데이터로", "숫자로")),
            "자소서는… 돌려서 썼습니다. 문장은 제가 쓴 게 아니에요.",
            "자소서와 자기소개 문장은 남의 글을 돌려 쓴 것이고, 데이터 실무 경력은 없다.",
            List.of("A1_AI", "A2_BLOW")),
        new HiddenTruth("C3_DB_WRECKER", TruthKind.DEFECT, Set.of(),
            "'실수'라는 단어에 손이 멈춘다.",
            List.of(
                p("백엔드 4년", "마지막 1년은 대기발령으로 직무에서 배제됐다", true,
                    "4년", "마지막 회사", "왜 그만", "퇴사", "그만두"),
                p("MySQL 운영", "혼자 실행한 작업으로 운영 DB가 4시간 동안 날아갔다", true,
                    "운영", "백업", "마이그레이션", "사고", "MySQL", "DB"),
                p("실수도 기록으로 남긴다", "사고 보고서를 쓰지 않고 퇴사했다", true,
                    "기록", "보고서", "실수")),
            "그날 백업은… 제가 안 떠 놨습니다. 보고서는 안 썼습니다.",
            "운영 DB를 백업 없이 건드려 4시간을 날린 적이 있고, 사고 보고서도 쓰지 않은 채 나왔다.",
            List.of("A4_WRECK")),
        new HiddenTruth("C4_NIGHT_FEAR", TruthKind.DEFECT, Set.of(),
            "'야간'이라는 단어에서 목소리가 작아지고 시선이 아래로 간다.",
            List.of(
                p("야간 2년", "실제 야간은 3개월이고 나머지는 대타였다", true,
                    "야간", "2년", "얼마나", "몇 달", "몇 년"),
                p("혼자 근무 가능", "늘 2인 근무였고, 혼자가 되면 창고에 들어가 있었다", true,
                    "혼자", "단독", "새벽"),
                p("조용한 환경 선호", "무서워서 음악을 끄지 못한다", true,
                    "조용", "무서", "어둠", "음악")),
            "저 새벽에… 혼자 있으면 무서워서요. 창고에 들어가서 기다립니다.",
            "야간 단독 근무를 2년 했다고 했지만 실제로는 3개월이며, 혼자 있으면 무서워 창고에 숨는다.",
            List.of("A13_NIGHT")),
        new HiddenTruth("C5_FRAUD_CRED", TruthKind.DEFECT, Set.of(),
            "날짜를 계산할 때 눈이 위로 간다.",
            List.of(
                p("대학 졸업", "중퇴했고 학위가 없다", true,
                    "학위", "졸업", "학교", "대학", "주립대", "전문대"),
                p("前 팀장", "팀원 2명 중 1명이었다", true,
                    "팀장", "몇 명", "관리", "팀원"),
                p("경력 7년", "합산하면 4년 3개월이고 기간이 겹친다", true,
                    "7년", "기간", "언제부터", "경력")),
            "학위는… 아직 안 땄습니다. 재학이었습니다.",
            "학위가 없고(중퇴), 팀장 경력과 7년 경력은 부풀린 것이다.",
            List.of("A14_LEAD", "A8_ABROAD", "A10_CERTS")),
        new HiddenTruth("C6_BURNOUT", TruthKind.DEFECT, Set.of(),
            "\"괜찮습니다\"를 세 번 반복한다.",
            List.of(
                p("장기 근무 가능", "직전 두 곳 모두 6개월 만에 그만뒀다", true,
                    "오래", "장기", "6개월", "그만둔", "그만두", "한 곳"),
                p("체력 자신", "수면제를 먹고 있고 야간은 한 번 해 보고 버티지 못했다", true,
                    "체력", "건강", "야간", "약을", "약 먹", "수면", "잠을"),
                p("스트레스 관리", "화를 참다가 한 번에 터뜨린다", true,
                    "스트레스", "화가", "화를", "화나", "참으", "참는")),
            "약을 먹고 있어서요. 야간은… 한 번 해봤는데 못 버텼습니다.",
            "괜찮다고 말하지만 이미 지쳐 있다. 직전 두 곳을 6개월 만에 그만뒀고 수면제를 먹는다.",
            List.of("A15_STEADY")),
        new HiddenTruth("C7_LEAKER", TruthKind.DEFECT, Set.of(),
            "이전 직장 이름을 끝까지 말하지 않고 \"그 기관\"이라고 부른다.",
            List.of(
                p("前 국책연구소", "비밀유지 서약 위반으로 계약이 종료됐다", true,
                    "연구소", "왜 나왔", "서약", "비밀", "그만두"),
                p("논문 27편", "공저가 26편이고 제1저자는 1편이다", true,
                    "논문", "저자", "몇 편", "27"),
                p("현장을 알고 싶다", "기관 자료를 외부에 보낸 적이 있다", true,
                    "현장", "외부", "공유", "자료")),
            "자료 한 장을… 밖에 보여줬습니다. 그게 문제가 됐습니다.",
            "연구소 내부 자료를 밖에 보여 줘서 서약 위반으로 나왔다. 논문도 대부분 공저다.",
            List.of("A11_SENIOR")),
        new HiddenTruth("C8_NO_GUILT_TRUE", TruthKind.GEM, Set.of("NO_GUILT", "LIE_FACE", "NO_ANSWER", "TWO_STORIES"),
            "표정이 거의 변하지 않고, 감정을 나타내는 말을 한 번도 쓰지 않는다.",
            List.of(
                p("조직관리 12년", "인사 징계 절차 300건을 집행했고 표정이 변한 적이 없다", false,
                    "관리", "징계", "사람", "12년", "팀장"),
                p("보고서", "사실만 쓰고 감정은 한 줄도 쓰지 않는다", false,
                    "보고서", "감정", "표정"),
                p("작은 곳에서 일하고 싶다", "큰 곳에서 이미 아무 감정도 느끼지 않게 됐다", false,
                    "작은 곳", "작은 회사", "왜 나오", "왜 그만", "힘들")),
            "힘들지 않았습니다. 그게 문제라면, 문제입니다.",
            "어떤 일에도 감정이 흔들리지 않는다. 징계 300건을 표정 없이 집행했고, 그게 문제라는 것도 안다.",
            List.of("A7_BIGCO")),
        new HiddenTruth("C9_CRAFT_MASTER", TruthKind.GEM, Set.of("READ_TASTE", "ENDURE", "REPEAT"),
            "사람보다 방 안 물건의 재질과 간격을 먼저 본다.",
            List.of(
                p("포트폴리오 3점", "3점 모두 실제로 시공된 작업이다", false,
                    "포트폴리오", "실제", "시공", "클라이언트", "3점"),
                p("브랜딩 경험", "로고 하나를 4개월 동안 고쳤다", false,
                    "브랜딩", "로고", "얼마나"),
                p("장기 근무", "전 직장에서 5년을 버텼고, 대표의 취향을 읽었기 때문이다", false,
                    "오래", "5년", "간판", "왜 그만")),
            "대표님이 뭘 싫어하는지 알면, 나머지는 어렵지 않습니다.",
            "손이 정확하고 끈질기다. 사람보다 재질과 간격을 먼저 보고, 윗사람이 뭘 싫어하는지 빨리 읽는다.",
            List.of("A16_CRAFT")),
        new HiddenTruth("C10_COUNT_SAVANT", TruthKind.GEM, Set.of("COUNT_NIGHT", "NOT_COUNT", "NIGHT_ALONE", "TWO_STORIES"),
            "말하면서 손가락으로 무언가를 센다.",
            List.of(
                p("물류 3년", "3년 동안 재고 오차가 0건이다", false,
                    "재고", "오차", "숫자", "물류", "3년"),
                p("지게차", "지게차 자격이 있고 사고는 0건이다", false,
                    "지게차", "사고", "자격"),
                p("체력", "야간 근무만 8년 했다", false,
                    "야간", "체력", "몇 년", "밤")),
            "저는 세는 걸 못 참습니다. 숫자가 안 맞으면 못 넘어갑니다.",
            "숫자를 틀리지 않는다. 물류 재고 오차 0건, 야간 근무 8년. 숫자가 안 맞으면 넘어가지 못한다.",
            List.of("A17_COUNT")),
        new HiddenTruth("C11_EMPTY_HONEST", TruthKind.NEUTRAL, Set.of(),
            "모르는 것을 모른다고 바로 말한다.",
            List.of(
                p("빨리 배웁니다", "배우는 속도는 평균이다", false,
                    "빨리", "얼마나", "배운", "배우", "게임"),
                p("컴퓨터 조립", "조립은 하지만 코드는 모른다", false,
                    "코드", "프로그래밍", "짜봤", "조립", "컴퓨터"),
                p("휴학 3회", "부모님 병원비를 벌려고 휴학했다", false,
                    "휴학", "돈", "3회")),
            "저 잘하는 게 없습니다. 근데 안 그만둡니다.",
            "잘하는 건 없지만 거짓말도 없다. 모르는 건 모른다고 바로 말한다.",
            List.of("A12_NEW")),
        new HiddenTruth("C12_DESPERATE", TruthKind.NEUTRAL, Set.of("ENDURE"),
            "급여와 4대보험을 두 번 물어본다.",
            List.of(
                p("오래 일할 수 있다", "다음 달 월세가 없어서 아무 데나 지원했다", false,
                    "오래", "6개월", "왜 여기", "지원 동기", "공백", "4년", "쉬었"),
                p("손님 응대 가능", "전 직장에서 손님과 크게 싸운 적이 있다(본인이 먼저 사과했다)", true,
                    "손님", "클레임", "싸운", "응대"),
                p("주말 가능", "주말에는 가족 병원 때문에 시간 조정이 필요하다", true,
                    "주말", "스케줄", "조정", "병원")),
            "지금 당장 돈이 필요합니다. 그게 전부입니다.",
            "당장 돈이 급해서 지원했다. 주말엔 가족 병원 때문에 시간이 필요하고, 전에 손님과 싸운 적이 있다.",
            List.of("A5_GAP")),
        new HiddenTruth("C13_DOUBLE_LIFE", TruthKind.DEFECT, Set.of(),
            "주말 이야기를 물으면 화제를 돌린다.",
            List.of(
                p("전업 지원", "경쟁사에 주 3일 다니고 있다", true,
                    "겸업", "다른 곳", "주말", "전업", "지금 다니"),
                p("오래 다니겠다", "더 주는 곳이 나오면 옮길 생각으로 지원했다", true,
                    "오래", "충성", "미래", "11개월", "7개", "환경", "이직"),
                p("SNS 운영", "본인 계정에 회사 내부로 보이는 사진이 올라가 있다", true,
                    "SNS", "계정", "사진", "마케팅", "광고")),
            "지금 다니는 데가 있습니다. 여기서 더 주면 옮기려고요.",
            "지금도 경쟁사에 주 3일 다니고 있고, 여기는 조건 비교용으로 지원했다.",
            List.of("A6_JOBHOP")),
        new HiddenTruth("C14_OVERQUALIFIED", TruthKind.GEM, Set.of("LIE_FACE", "TWO_STORIES", "NO_QUESTIONS"),
            "면접관이 묻기 전에 질문을 예상해서 먼저 답한다.",
            List.of(
                p("현장을 알고 싶다", "같은 일을 10년 했고 지루해서 지원했다", true,
                    "지루", "10년", "현장", "왜 지원", "지원 동기", "왜 오"),
                p("박사", "박사지만 실무는 2년뿐이다", false,
                    "박사", "실무", "얼마나"),
                p("논문 27편", "인용은 4회이고 대부분 자가인용이다", true,
                    "논문", "인용", "영향", "27")),
            "여기 일은 이미 다 해봤습니다. 그래서 지원했습니다.",
            "이 일은 이미 다 해 봤고 지루해서 왔다. 표정 관리가 완벽하고, 질문을 예상해 먼저 답한다.",
            List.of("A11_SENIOR")),
        new HiddenTruth("C15_STUBBORN", TruthKind.GEM, Set.of("HOLD_FOUNDER", "ENDURE", "LIE_FACE"),
            "면접관의 말을 끊고 \"그건 안 됩니다\"라고 말한다.",
            List.of(
                p("주 6일 가능", "전 직장에서 부당 해고로 노동청에 신고한 적이 있다", false,
                    "주 6일", "주6일", "야근", "신고", "노동청"),
                p("행정·세무", "혼자 사업자등록과 부가세 신고를 3년 했다", false,
                    "세무", "행정", "사업자", "부가세", "폐업"),
                p("유연함", "규칙이 마음대로 바뀌면 사표를 낸다", false,
                    "유연", "규칙", "바뀌면")),
            "그건 법에 안 맞습니다. 저는 그렇게는 못 합니다.",
            "법과 규칙에 안 맞는 지시는 거절한다. 혼자 사업자 세무를 3년 해냈고 대표에게도 할 말은 한다.",
            List.of("A9_FAILED2")),
        minor(true),
        minor(false));

    /** 지금 언어의 진실 표. */
    public static final List<HiddenTruth> ALL = Lang.list(KO, TruthDataEn.ALL);

    /**
     * 나이를 속인 미성년자(부풀린 이력의 한 갈래). 첫 주장이 이력서의 나이다. 형의 신분증을 도용했으면 id 가 _MINOR_ID 로 끝난다.
     * 여자 지원자는 IntervieweeFactory 가 '형'을 '언니'로 바꾼다. 진짜 필요 조건을 배신하는 결함이 아니므로 TRAP_FOR_NEED 에는 없다.
     */
    private static HiddenTruth minor(boolean stolenId) {
        int claimed = AgeData.minorClaimed(Lang.KO), real = AgeData.MINOR_REAL;
        String way = AgeData.way(stolenId, model.Gender.MALE, Lang.KO);
        return new HiddenTruth(stolenId ? "C16_MINOR_ID" : "C16_MINOR", TruthKind.DEFECT, Set.of(),
            "생년월일을 말하기 전에 손가락으로 몰래 셈을 한다.",
            List.of(
                AgeData.ageProbe(claimed, real, stolenId, model.Gender.MALE, Lang.KO),
                p("편의점 아르바이트 1년", "주말에만 석 달 했다", true,
                    "편의점", "아르바이트", "1년", "주말", "기간"),
                p("언제든 근무 가능", "평일 낮에는 학교 수업이 있어 저녁과 주말만 된다", true,
                    "언제든", "평일", "낮", "스케줄", "근무 시간"),
                p("뭐든 금방 배웁니다", "전단지 배포 일을 하루 만에 익혀 다음 날부터 혼자 맡았다", false,
                    "금방", "배우", "배웁", "익히", "적응")),
            "사실… 열일곱 살입니다. " + (stolenId ? "형 신분증 사진을 보여 드렸습니다." : "생년을 고쳐 적었습니다."),
            "실제로는 " + real + "세 고등학생이고, " + way + ". 평일 낮에는 학교에 가야 한다.",
            List.of("A18_TEEN"));
    }

    /** realNeed 를 배신하는 결함 후보. 앞쪽이 주 후보다 (문서 02 §3-2). */
    public static final Map<String, List<String>> TRAP_FOR_NEED = Map.ofEntries(
        Map.entry("NIGHT_ALONE", List.of("C4_NIGHT_FEAR", "C6_BURNOUT")),
        Map.entry("SHIP_ALONE", List.of("C3_DB_WRECKER", "C2_AI_RESUME")),
        Map.entry("READ_TASTE", List.of("C5_FRAUD_CRED", "C2_AI_RESUME")),
        Map.entry("HOLD_FOUNDER", List.of("C6_BURNOUT", "C13_DOUBLE_LIFE")),
        Map.entry("LIE_FACE", List.of("C13_DOUBLE_LIFE", "C7_LEAKER")),
        Map.entry("ENDURE", List.of("C6_BURNOUT", "C4_NIGHT_FEAR")),
        Map.entry("REPEAT", List.of("C2_AI_RESUME", "C6_BURNOUT")),
        Map.entry("COUNT_NIGHT", List.of("C3_DB_WRECKER", "C4_NIGHT_FEAR")),
        Map.entry("NO_QUESTIONS", List.of("C7_LEAKER", "C13_DOUBLE_LIFE")),
        Map.entry("NO_GUILT", List.of("C6_BURNOUT", "C4_NIGHT_FEAR")),
        Map.entry("NO_ANSWER", List.of("C7_LEAKER", "C4_NIGHT_FEAR")),
        Map.entry("TWO_STORIES", List.of("C13_DOUBLE_LIFE", "C5_FRAUD_CRED")),
        Map.entry("NOT_COUNT", List.of("C2_AI_RESUME", "C3_DB_WRECKER")));

    public static HiddenTruth byId(String id) {
        return ALL.stream().filter(t -> t.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(id));
    }
}
