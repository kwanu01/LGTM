package data;

import java.util.List;
import java.util.Map;
import model.Lang;
import model.Role;
import model.Tone;

/**
 * 90일 보고서 문장 표 (문서 02 §9-3). 채용자 관찰 3줄, 탈락자 근황, 등급별 고정 코멘트.
 * {boss} 는 배경의 면접관 정체로 바뀐다. 영어판 문장은 EpilogueTextEn 에 있고, 아래 공개 메서드가 지금 언어의 표를 고른다.
 */
public final class EpilogueText {
    private EpilogueText() {}

    /** 보고서 한 줄. label 은 "3주차"나 "D+27" 같은 시점. */
    public record Line(String label, String text) {}

    private static Line l(String label, String text) { return new Line(label, text); }

    private record Pair(List<Line> mundane, List<Line> secret) {}

    private static final Map<String, Pair> HIRE = Map.ofEntries(
        Map.entry("C1_REAL_GENIUS", new Pair(
            List.of(l("1주차", "인수인계 문서를 읽고 질문을 하나도 하지 않았습니다."),
                    l("3주차", "혼자 배포를 끝냈습니다. 아무도 몰랐습니다."),
                    l("3개월", "장애 0건. 회의에서는 한 번 말했습니다.")),
            List.of(l("D+3", "그는 창을 한 번도 보지 않았습니다."),
                    l("D+40", "관측 기록 누락 0건. 그는 아무것도 묻지 않았습니다."),
                    l("D+90", "그는 아무 말도 하지 않았고, 우리도 묻지 않았습니다.")))),
        Map.entry("C2_AI_RESUME", new Pair(
            List.of(l("1주차", "자기소개는 완벽했습니다. 그다음 문장부터 어색했습니다."),
                    l("2주차", "회의에서 자소서 문장을 그대로 읽었습니다."),
                    l("6주차", "쿼리 요청에 \"데이터로 말하겠습니다\"라고 답했습니다.")),
            List.of(l("D+4", "서약서에 다른 사람의 문장이 섞여 있었습니다."),
                    l("D+19", "보고서에 다른 부서 문장이 섞여 있었습니다."),
                    l("D+33", "그는 자신이 쓴 보고서를 처음 보는 것처럼 읽었습니다.")))),
        Map.entry("C3_DB_WRECKER", new Pair(
            List.of(l("2주차", "마이그레이션 스크립트를 \"정리\"했습니다."),
                    l("3주차", "운영 DB가 4시간 동안 존재하지 않았습니다."),
                    l("6주차", "그는 사직서 대신 사과 메일을 보냈습니다. 첨부는 없었습니다.")),
            List.of(l("D+14", "기록 보존 스크립트를 \"정리\"했습니다."),
                    l("D+27", "격리 기록 4시간이 비어 있습니다."),
                    l("D+28", "그 4시간 동안 무엇이 있었는지는 기록되지 않았습니다.")))),
        Map.entry("C4_NIGHT_FEAR", new Pair(
            List.of(l("1주차", "진열과 폐기는 완벽했습니다."),
                    l("3주차", "새벽 2시, 창고에서 40분간 나오지 않았습니다."),
                    l("5주차", "도둑이 들어왔을 때 자리를 지킨 건 {boss} 쪽이었습니다.")),
            List.of(l("D+5", "야간 교대 첫날, 조명을 끄지 말아 달라고 요청했습니다."),
                    l("D+11", "야간 순찰 기록이 두 번 비었습니다."),
                    l("D+12", "그는 그 시간에 창고 안쪽에 있었다고 진술했습니다. 창고는 잠겨 있었습니다.")))),
        Map.entry("C5_FRAUD_CRED", new Pair(
            List.of(l("1주차", "인사 시스템에 학위가 등록되지 않았습니다."),
                    l("4주차", "팀장 경험을 살려 회의를 주재했습니다. 회의는 2시간이었습니다."),
                    l("7주차", "경력 증명서가 도착했습니다. 기간이 두 번 겹쳐 있었습니다.")),
            List.of(l("D+6", "신원 대조에서 서류 1장이 일치하지 않았습니다."),
                    l("D+20", "그는 재학 증명서를 제출했습니다. 그 학교에는 그 학과가 없습니다."),
                    l("D+21", "이후 그의 서류철은 두께가 줄었습니다.")))),
        Map.entry("C6_BURNOUT", new Pair(
            List.of(l("1주차", "\"괜찮습니다\"를 하루에 열한 번 말했습니다."),
                    l("4주차", "야간 근무표를 받고 한 시간 동안 같은 칸을 봤습니다."),
                    l("6주차", "두 번 결근하고 사직서를 냈습니다.")),
            List.of(l("D+8", "교육 일정을 전부 소화했습니다. 표정은 기록되지 않았습니다."),
                    l("D+22", "교대 근무 중 3시간 실신했습니다."),
                    l("D+23", "그는 \"괜찮습니다\"라고 말하며 복귀를 신청했습니다. 반려되었습니다.")))),
        Map.entry("C7_LEAKER", new Pair(
            List.of(l("2주차", "이전 직장 이야기를 할 때마다 \"그 기관\"이라고 불렀습니다."),
                    l("4주차", "거래처에 내부 견적서를 보냈습니다."),
                    l("5주차", "그는 공유가 원래 업무인 줄 알았다고 말했습니다.")),
            List.of(l("D+9", "출입 기록에 없는 층에서 그의 사원증이 찍혔습니다."),
                    l("D+18", "외부로 나간 자료 1건이 회수되었습니다."),
                    l("D+19", "회수된 자료의 사본 수는 기록되지 않았습니다.")))),
        Map.entry("C8_NO_GUILT_TRUE", new Pair(
            List.of(l("1주차", "가장 까다로운 손님을 맡겼습니다. 손님이 먼저 사과했습니다."),
                    l("3개월", "표정이 변하지 않았습니다. 클레임 0건."),
                    l("D+90", "회식에서 웃은 적이 없습니다. 아무도 그걸 문제 삼지 않았습니다.")),
            List.of(l("D+12", "첫 집행을 마치고 점심을 정시에 먹었습니다."),
                    l("D+90", "징계 3건 집행. 감정 기록 없음."),
                    l("D+91", "그는 다음 분기 일정을 먼저 물었습니다.")))),
        Map.entry("C9_CRAFT_MASTER", new Pair(
            List.of(l("2주차", "기각된 시안을 다시 꺼냈고, {boss}가 채택했습니다."),
                    l("6주차", "간판 글자 간격을 2밀리미터 옮겼습니다. 손님이 늘었습니다."),
                    l("3개월", "{boss}가 싫어하는 색을 {boss}보다 먼저 말했습니다.")),
            List.of(l("D+30", "위장 회사 로고를 하루 만에 바꿨습니다."),
                    l("D+44", "번호 없던 문에 그가 만든 명패가 붙었습니다. 아무도 이상하게 보지 않습니다."),
                    l("D+90", "상부는 그의 시안 중 하나를 계속 보고 있습니다.")))),
        Map.entry("C10_COUNT_SAVANT", new Pair(
            List.of(l("1주차", "재고 대장 3년치를 하루 만에 맞췄습니다."),
                    l("3개월", "재고 오차 0건. 야간 8년차답게 졸았습니다."),
                    l("D+90", "그는 퇴근 전에 의자 개수를 셉니다. 늘 맞습니다.")),
            List.of(l("D+12", "정제 대기열이 몇 장인지 묻지 않고 처리했습니다."),
                    l("D+55", "4만 장 중 중복 0건. 그는 세지 않았습니다."),
                    l("D+90", "그는 손가락으로 무언가를 세다가 멈췄습니다. 그 뒤로 세지 않았습니다.")))),
        Map.entry("C11_EMPTY_HONEST", new Pair(
            List.of(l("1주차", "모르는 것을 모른다고 네 번 말했습니다."),
                    l("3개월", "무사고. 특별한 일도 없었습니다."),
                    l("D+90", "그는 아직 다닙니다.")),
            List.of(l("D+7", "규정집에서 이해하지 못한 부분을 표시해 돌려줬습니다."),
                    l("D+90", "이상 없음. 이상도 없음."),
                    l("D+91", "그는 다음 계약서에도 서명했습니다.")))),
        Map.entry("C12_DESPERATE", new Pair(
            List.of(l("2주차", "4대보험을 다시 물었습니다."),
                    l("4주차", "주말 근무를 바꿔 달라고 했습니다. 바꿔 줬습니다."),
                    l("6개월", "계약 기간을 채웠습니다. 더 있겠다고 했습니다.")),
            List.of(l("D+15", "급여일 전날 근무표를 두 번 확인했습니다."),
                    l("D+60", "급여 문의 2회. 근무 평정 보통."),
                    l("D+90", "그는 계약 연장 서류를 가장 먼저 냈습니다.")))),
        Map.entry("C13_DOUBLE_LIFE", new Pair(
            List.of(l("2주차", "월요일마다 피곤해 보였습니다."),
                    l("5주차", "경쟁사에 다니는 것이 확인되었습니다."),
                    l("6주차", "그는 두 회사의 신제품을 같은 날 홍보했습니다.")),
            List.of(l("D+10", "그는 출입증을 두 개 갖고 있었습니다."),
                    l("D+24", "다른 부서에 동시 등록된 이름이 있었습니다."),
                    l("D+25", "어느 부서가 원래 그의 소속이었는지는 확인되지 않았습니다.")))),
        Map.entry("C14_OVERQUALIFIED", new Pair(
            List.of(l("2주차", "업무를 전부 혼자 끝냈습니다."),
                    l("3주차", "지루해했습니다. {boss}의 업무를 가져갔습니다."),
                    l("3개월", "{boss}가 그에게 조언을 구했습니다.")),
            List.of(l("D+20", "질문 금지 규정을 질문 없이 지켰습니다."),
                    l("D+35", "상부 보고서를 대신 썼습니다. 문체가 달랐습니다."),
                    l("D+70", "그가 다음 면접관 후보로 올라왔습니다.")))),
        Map.entry("C15_STUBBORN", new Pair(
            List.of(l("1주차", "근로계약서 조항 하나를 지적하고 고쳤습니다."),
                    l("5주차", "{boss}의 주말 연락에 월요일에 답했습니다."),
                    l("3개월", "{boss}는 처음으로 정시에 퇴근했습니다.")),
            List.of(l("D+9", "규정 위반 지시를 거부했습니다. 규정이 바뀌었습니다."),
                    l("D+31", "그는 바뀐 규정을 다시 출력해 서명받았습니다."),
                    l("D+90", "그의 서명이 있는 문서는 전부 아직 유효합니다.")))),
        Map.entry("C16_MINOR_ID", new Pair(
            List.of(l("1주차", "손님 응대가 빨랐습니다. 신분증 사본은 다음 주에 낸다고 했습니다."),
                    l("3주차", "4대보험 신고에서 주민등록번호가 맞지 않았습니다. 가족의 신분증이었습니다."),
                    l("4주차", "신분증 도용 건으로 경찰서에서 연락이 왔습니다. 계약을 해지했습니다.")),
            List.of(l("D+7", "출입증 사진과 얼굴이 맞지 않았습니다."),
                    l("D+21", "출입증의 생년월일은 가족의 것이었습니다. 실제 나이는 열일곱이었습니다."),
                    l("D+22", "계약은 해지되었습니다. 출입증은 회수되었습니다.")))),
        Map.entry("C16_MINOR", new Pair(
            List.of(l("1주차", "손님 응대가 빨랐습니다. 평일 낮 근무는 빼 달라고 했습니다."),
                    l("3주차", "부모님이 가게로 찾아왔습니다. 열일곱 살이었습니다."),
                    l("4주차", "친권자 동의서가 없어 계약을 해지했습니다.")),
            List.of(l("D+7", "평일 낮 호출에 한 번도 응하지 않았습니다."),
                    l("D+21", "보호자가 기관에 연락했습니다. 실제 나이는 열일곱이었습니다."),
                    l("D+22", "계약은 해지되었습니다.")))));

    /** 탈락자가 다른 곳에서 보여 준 모습. 성공 서사가 아닐 때 쓴다. */
    private static final Map<String, String[]> ELSEWHERE = Map.ofEntries(
        Map.entry("C1_REAL_GENIUS", new String[] {"오픈소스 저장소에 커밋을 계속 올리고 있습니다. 사용자가 늘었습니다.",
            "외부 저장소에서 그의 커밋이 계속 확인됩니다. 내용은 판독 불가."}),
        Map.entry("C2_AI_RESUME", new String[] {"다른 회사 면접에서 같은 자기소개를 했습니다. 붙었습니다.",
            "다른 기관 지원서에서 같은 문장이 세 건 발견되었습니다."}),
        Map.entry("C3_DB_WRECKER", new String[] {"다른 회사에서 운영 DB 권한을 받았습니다. 그 회사는 지금 채용 중입니다.",
            "타 기관 기록 보관소에 채용되었습니다. 그곳의 기록 4시간이 비었습니다."}),
        Map.entry("C4_NIGHT_FEAR", new String[] {"주간 카페에서 일하고 있습니다. 밤에는 불을 켜고 잡니다.",
            "주간 근무로 다른 곳에 들어갔습니다. 야간 배치를 두 번 거절했습니다."}),
        Map.entry("C5_FRAUD_CRED", new String[] {"다른 회사에 팀장으로 입사했습니다. 팀원은 없습니다.",
            "다른 기관 신원 조회에서 서류가 반려되었습니다. 사유는 우리와 같습니다."}),
        Map.entry("C6_BURNOUT", new String[] {"한 달 쉬었다고 합니다. 연락은 \"괜찮습니다\"로 끝났습니다.",
            "휴직 중입니다. 사유란에는 '괜찮음'이라고 적혀 있습니다."}),
        Map.entry("C7_LEAKER", new String[] {"다른 연구소 자문을 맡았습니다. 그 연구소 자료가 커뮤니티에 올라왔습니다.",
            "그가 다른 곳에 쓴 글에 귀 기관의 층수가 나옵니다. 틀렸습니다."}),
        Map.entry("C8_NO_GUILT_TRUE", new String[] {"대기업 인사팀으로 돌아갔습니다. 표정은 그대로입니다.",
            "다른 부서에서 징계를 집행하고 있습니다. 그는 귀 기관을 기억하지 않습니다."}),
        Map.entry("C9_CRAFT_MASTER", new String[] {"작은 간판집에서 일합니다. 그 골목 간판이 전부 바뀌었습니다.",
            "그가 만든 명패가 다른 기관 문에 붙어 있습니다. 번호는 없습니다."}),
        Map.entry("C10_COUNT_SAVANT", new String[] {"다른 물류센터 야간 반장이 되었습니다. 재고 오차 0건.",
            "다른 정제반에서 일합니다. 장수를 세지 않는다고 합니다."}),
        Map.entry("C11_EMPTY_HONEST", new String[] {"편의점 주간 근무를 시작했습니다. 3개월 무사고.",
            "다른 곳의 계약서에 서명했습니다. 이상 없음."}),
        Map.entry("C12_DESPERATE", new String[] {"근처 식당에서 일하고 있습니다. 6개월을 채웠습니다.",
            "다른 곳에서 급여 문의를 두 번 했다고 합니다. 근무는 계속 중입니다."}),
        Map.entry("C13_DOUBLE_LIFE", new String[] {"경쟁사 정규직으로 전환되었습니다. 귀사 면접 이야기를 SNS에 올렸습니다.",
            "그의 계정에 번호 없는 문 사진이 올라왔다가 지워졌습니다."}),
        Map.entry("C14_OVERQUALIFIED", new String[] {"강의를 시작했습니다. 수강생은 면접관들입니다.",
            "다른 기관 면접관이 되었습니다. 질문하지 않는 면접관입니다."}),
        Map.entry("C15_STUBBORN", new String[] {"다른 1인 법인에서 근로계약서를 고쳤습니다. 대표가 고맙다고 했습니다.",
            "다른 기관의 규정 한 줄이 그 덕분에 바뀌었습니다."}),
        Map.entry("C16_MINOR_ID", new String[] {"다른 가게에서 같은 신분증으로 일을 구했다가 일주일 만에 들통났습니다.",
            "다른 기관 신원 조회에서 생년월일이 맞지 않아 반려되었습니다."}),
        Map.entry("C16_MINOR", new String[] {"학교 앞 분식집에서 주말에만 일합니다. 이번에는 나이를 그대로 적었습니다.",
            "다른 기관 신원 조회에서 생년월일이 맞지 않아 반려되었습니다."}));

    /** realNeed 와 맞던 탈락자의 성공 서사. 라운드당 최대 1건만 쓴다. */
    private static final List<String> SUCCESS_MUNDANE = List.of(
        "경쟁사에서 같은 일을 하고 있습니다. 연봉은 두 배입니다.",
        "귀사가 못 한 일을 했습니다. 뉴스에 났습니다.",
        "같은 업종에서 지점장이 되었습니다.",
        "원래 지원한 다른 곳에서 3개월 만에 핵심 인력이 되었습니다.");
    private static final List<String> SUCCESS_SECRET = List.of(
        "다른 기관에서 같은 업무를 맡았습니다. 그 기관에는 사고가 없습니다.",
        "경쟁 위장 회사에서 같은 일을 하고 있습니다. 연봉은 두 배입니다.",
        "그의 업무 방식이 타 부서 표준 문서에 실렸습니다. 출처는 표기되지 않았습니다.");

    private static final String KNOWS_TAIL = "그는 귀사의 채용 공고를 외부에 문의했습니다.";

    /** 회사에 대해 뭔가 아는 변주(D4_KNOWS)의 탈락자 근황 뒤에 붙는 문장. */
    public static String knowsTail() { return Lang.en() ? EpilogueTextEn.KNOWS_TAIL : KNOWS_TAIL; }

    private static final Map<String, Line[]> QUIRK = Map.of(
        "D1_IS_AI", new Line[] {l("4주차", "급여 명세서를 학습 데이터로 분류했습니다."),
            l("D+17", "그는 자신의 컷오프 이후 사건은 기록할 수 없다고 했습니다.")},
        "D2_PAST", new Line[] {l("4주차", "\"예전에도 이 고을 장부를 맡았다\"고 했습니다. 장부는 맞았습니다."),
            l("D+17", "그는 이곳을 '관아'라고 부릅니다. 아무도 고치지 않았습니다.")},
        "D3_OBJECT", new Line[] {l("4주차", "라벨 없는 병을 사물함에 두고 갔습니다. 아무도 열지 않았습니다."),
            l("D+17", "그의 주머니에서 나온 열쇠가 번호 없는 문에 맞았습니다.")},
        "D4_KNOWS", new Line[] {l("4주차", "3층 창고 위치를 물었습니다. 건물은 2층입니다."),
            l("D+17", "그는 출근 첫날 3층으로 바로 갔습니다. 3층은 도면에 없습니다.")},
        "D5_COUNTS", new Line[] {l("4주차", "매일 아침 의자 수를 보고합니다. 아무도 요청하지 않았습니다."),
            l("D+17", "형광등을 세다가 하나가 더 있다고 보고했습니다. 확인 중입니다.")},
        "D6_SINGS", new Line[] {l("4주차", "응대 멘트를 노래로 바꿨습니다. 클레임 1건, 칭찬 2건."),
            l("D+17", "업무 보고 끝을 노래로 맺었습니다. 기록원은 가사를 받아 적었습니다.")},
        "D7_NONAME", new Line[] {l("4주차", "명찰과 다른 이름으로 전화를 받습니다."),
            l("D+17", "인사 기록상 그의 이름은 두 개입니다. 둘 다 유효합니다.")},
        "D8_FUTURE", new Line[] {l("4주차", "연말정산 서류에 2031년이라고 적었습니다."),
            l("D+17", "그가 2031년이라고 적은 보고서는 반려되지 않았습니다.")});

    private static final Line[] BROKEN = {
        l("5주차", "면접 이야기가 나오자 말을 멈췄습니다. 상담 기록 1건."),
        l("D+16", "심리 평정 재검 대상으로 분류되었습니다. 사유는 면접 기록입니다.")};
    private static final Line[] ANGRY = {
        l("2주차", "회의 때마다 질문의 의도를 먼저 되물었습니다."),
        l("D+13", "상급자 면담에서 근거를 요구했습니다. 면담 기록은 한 줄입니다.")};

    private static final List<Line> REFUSED_MUNDANE = List.of(
        l("1주차", "합격 통보 다음 날, 그는 채용을 거절했습니다."),
        l("", "\"이런 곳에 오래 있고 싶지 않습니다.\""),
        l("2주차", "채용 공고가 다시 올라갔습니다. 요구 조건이 하나 늘었습니다."));
    private static final List<Line> REFUSED_SECRET = List.of(
        l("D+1", "채용 거절. 사유란에 면접 기록 일부가 인용되었습니다."),
        l("D+2", "\"이런 곳에 오래 있고 싶지 않습니다.\""),
        l("D+3", "재공고. 지원자 3명. 면접관 동일."));

    /** 모델이 쓴 채용자 관찰 3줄의 시점. */
    private static final List<String> WRITTEN_MUNDANE = List.of("1주차", "4주차", "3개월");
    private static final List<String> WRITTEN_SECRET = List.of("D+7", "D+30", "D+90");

    /** 모델이 쓴 보고서 문장이 검사를 통과하지 못했을 때 쓰는 역할별 공통 문장 (일상계, 기밀계). */
    private static final Map<Role, List<List<String>>> COMMON_HIRE = Map.of(
        Role.TRAP, List.of(
            List.of("첫 주에는 이력서대로 보였습니다.", "이력서에 적힌 일을 맡기자 처리가 멈췄습니다.",
                "그 일은 결국 다른 사람이 처음부터 다시 했습니다."),
            List.of("첫 주 평정은 이력서와 일치했습니다.", "이력서에 적힌 업무를 배정한 날, 기록이 비었습니다.",
                "그가 맡았던 기록은 전부 재검토 대상입니다.")),
        Role.GEM, List.of(
            List.of("눈에 띄지 않았습니다. 묻는 말에만 답했습니다.", "맡긴 일이 말없이 끝나 있었습니다.",
                "그 자리에 사람이 필요하다는 말이 더는 나오지 않습니다."),
            List.of("특이사항 없음. 그는 지시를 되묻지 않았습니다.", "담당 구역 사고 0건.",
                "그는 아직 그 자리에 있습니다. 보고할 것이 없습니다.")),
        Role.BASE, List.of(
            List.of("시킨 일을 시킨 만큼 했습니다.", "지각 한 번, 실수 한 번. 둘 다 본인이 먼저 말했습니다.",
                "특별한 일은 없었습니다."),
            List.of("적응 기간 이상 없음.", "경미한 절차 위반 1건. 본인 보고.", "평정 보통. 계속 근무 중입니다.")));
    private static final Map<Role, String[]> COMMON_ELSEWHERE = Map.of(
        Role.TRAP, new String[] {"다른 곳에 같은 이력서로 합격했습니다.", "다른 기관 지원서에서 같은 이력이 확인되었습니다."},
        Role.GEM, new String[] {"다른 곳에서 비슷한 일을 하고 있습니다. 조용히 잘한다고 합니다.",
            "다른 기관에서 같은 업무를 맡았습니다. 보고된 사고는 없습니다."},
        Role.BASE, new String[] {"다른 곳에 들어가 무난하게 다니고 있습니다.", "다른 곳의 계약서에 서명했습니다. 이상 없음."});

    /** 모델이 쓴 채용자 관찰 3줄에 시점을 붙인다. 비었으면 역할별 공통 문장. */
    public static List<Line> written(List<String> notes, Role role, Tone tone) {
        if (Lang.en()) return EpilogueTextEn.written(notes, role, tone);
        var texts = notes.size() == 3 ? notes : COMMON_HIRE.get(role).get(idx(tone));
        var labels = tone == Tone.MUNDANE ? WRITTEN_MUNDANE : WRITTEN_SECRET;
        var out = new java.util.ArrayList<Line>();
        for (int i = 0; i < 3; i++) out.add(l(labels.get(i), texts.get(i)));
        return List.copyOf(out);
    }

    /** 모델이 쓴 탈락 후 근황. 비었으면 역할별 공통 문장. */
    public static String writtenElsewhere(String note, Role role, Tone tone) {
        if (Lang.en()) return EpilogueTextEn.writtenElsewhere(note, role, tone);
        return note == null || note.isBlank() ? COMMON_ELSEWHERE.get(role)[idx(tone)] : note;
    }

    private static int idx(Tone tone) { return tone == Tone.MUNDANE ? 0 : 1; }

    public static List<Line> hire(String truthId, Tone tone, String boss) {
        if (Lang.en()) return EpilogueTextEn.hire(truthId, tone, boss);
        var pair = HIRE.get(truthId);
        var lines = tone == Tone.MUNDANE ? pair.mundane() : pair.secret();
        return lines.stream().map(x -> l(x.label(), withBoss(x.text(), boss))).toList();
    }

    /** {boss}가 / {boss}는 의 조사를 받침에 맞춘다. */
    static String withBoss(String text, String boss) {
        boolean batchim = hasBatchim(boss);
        return text.replace("{boss}가", boss + (batchim ? "이" : "가"))
            .replace("{boss}는", boss + (batchim ? "은" : "는"))
            .replace("{boss}", boss);
    }

    public static boolean hasBatchim(String word) {
        if (word.isEmpty()) return false;
        char last = word.charAt(word.length() - 1);
        if (last < 0xAC00 || last > 0xD7A3) return false;
        return (last - 0xAC00) % 28 != 0;
    }

    public static List<Line> refused(Tone tone) {
        if (Lang.en()) return EpilogueTextEn.refused(tone);
        return tone == Tone.MUNDANE ? REFUSED_MUNDANE : REFUSED_SECRET;
    }

    public static Line broken(Tone tone) { return Lang.en() ? EpilogueTextEn.broken(tone) : BROKEN[idx(tone)]; }

    public static Line angry(Tone tone) { return Lang.en() ? EpilogueTextEn.angry(tone) : ANGRY[idx(tone)]; }

    public static Line quirk(String quirkId, Tone tone) {
        return Lang.en() ? EpilogueTextEn.quirk(quirkId, tone) : QUIRK.get(quirkId)[idx(tone)];
    }

    public static String elsewhere(String truthId, Tone tone) {
        return Lang.en() ? EpilogueTextEn.elsewhere(truthId, tone) : ELSEWHERE.get(truthId)[idx(tone)];
    }

    public static List<String> success(Tone tone) {
        if (Lang.en()) return EpilogueTextEn.success(tone);
        return tone == Tone.MUNDANE ? SUCCESS_MUNDANE : SUCCESS_SECRET;
    }

    /** LLM 코멘트가 실패했을 때 쓰는 등급별 고정 문장. */
    public static String gradeComment(String grade) {
        if (Lang.en()) return EpilogueTextEn.gradeComment(grade);
        return switch (grade) {
            case "S" -> "아무 일도 없었습니다. 최고의 실적입니다.";
            case "A" -> "한 사람을 놓쳤고, 한 사람을 지켰습니다.";
            case "B" -> "무난했습니다. 무난함도 비용입니다.";
            case "C" -> "판단은 했습니다. 근거가 모자랐습니다.";
            case "D" -> "그가 숨긴 것은 면접에서 확인 가능했습니다.";
            default -> "이력서 3줄 중 1줄은 사실이었습니다.";
        };
    }
}
