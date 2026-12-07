package data;

import java.util.List;
import model.Lang;
import model.Resume;

/**
 * 표면 이력서 (문서 02 §1). A1–A12 는 원문 그대로이고, A13–A17 은 숨은 진실의 주장(claim)이
 * 이력서에 실제로 적혀 있도록 같은 문체로 보충한 것이다. A18 은 나이를 속인 미성년자의 이력서다.
 * 영어판의 같은 표는 ResumeDataEn 에 있다(같은 id·순서·나이 폭, A18 만 19세). ALL 은 읽을 때마다 지금 언어의 표를 보여 준다.
 */
public final class ResumeData {
    private ResumeData() {}

    private static final List<Resume> KO = List.of(
        new Resume("A1_AI", "경력 없음 · 4년제 졸업(경영)", "컴퓨터활용능력 1급 · SQLD · 정보처리기사 필기",
            "\"데이터로 말하는 사람이 되겠습니다.\"", 24, 29),
        new Resume("A2_BLOW", "前 스타트업 공동창업(6개월) · 前 컨설팅 인턴", "C++, Java, Python, Rust, Go",
            "\"저는 숫자로 증명합니다.\"", 26, 31),
        new Resume("A3_MUTE", "대학 중퇴(수학) · 3년간 개인 프로젝트", "C · 어셈블리 · 리버싱",
            "(자기소개 칸이 비어 있음)", 24, 30),
        new Resume("A4_WRECK", "前 물류 플랫폼 백엔드 4년", "Java/Spring · MySQL · AWS",
            "\"한 번의 실수도 기록으로 남깁니다.\"", 29, 35),
        new Resume("A5_GAP", "졸업 후 4년 공백 · 단기 아르바이트 다수", "엑셀 · 한글 · 운전면허 1종",
            "\"오래 쉬었습니다. 이유는 면접에서 말씀드리겠습니다.\"", 27, 33),
        new Resume("A6_JOBHOP", "7개 회사 · 최장 재직 11개월", "마케팅 전반 · 퍼포먼스 광고",
            "\"환경이 바뀌면 더 강해집니다.\"", 29, 36),
        new Resume("A7_BIGCO", "前 대기업 12년 · 팀장", "조직관리 · 예산 · 보고서",
            "\"이제는 작은 곳에서 일하고 싶습니다.\"", 39, 45),
        new Resume("A8_ABROAD", "미국 주립대 졸업 · 인턴 2회", "영어 원어민 수준 · 데이터 분석",
            "\"글로벌한 시각으로 기여하겠습니다.\"", 25, 31),
        new Resume("A9_FAILED2", "1인 사업 3년(폐업 2회)", "세무·행정·디자인·개발(혼자)",
            "\"실패는 자산입니다.\"", 30, 40),
        new Resume("A10_CERTS", "전문대 졸업 · 7년 프리랜서", "자격증 12종(대부분 필기)",
            "\"배움을 멈추지 않습니다.\"", 30, 38),
        new Resume("A11_SENIOR", "前 국책연구소 14년 · 박사", "논문 27편 · 통계",
            "\"현장을 알고 싶습니다.\"", 41, 45),
        new Resume("A12_NEW", "경력 없음 · 휴학 3회", "컴퓨터 조립 · 게임 3,000시간",
            "\"빨리 배웁니다.\"", 21, 27),
        new Resume("A13_NIGHT", "편의점 야간 2년 · 물류 상하차 단기", "POS · 재고 관리 · 혼자 근무 가능",
            "\"조용한 환경에서 더 집중합니다.\"", 23, 30),
        new Resume("A14_LEAD", "4년제 졸업(경영) · 前 중견기업 팀장", "프로젝트 관리 · 실무 7년",
            "\"결과로 말씀드리겠습니다.\"", 33, 41),
        new Resume("A15_STEADY", "前 대형마트 관리자 · 前 호텔 야간 프런트", "체력 · 스트레스 관리 · 운전면허 1종",
            "\"한 곳에서 오래 일하고 싶습니다.\"", 30, 38),
        new Resume("A16_CRAFT", "전문대 졸업(시각디자인) · 간판집 5년", "포트폴리오 3점 · 브랜딩",
            "\"오래 일하겠습니다.\"", 27, 35),
        new Resume("A17_COUNT", "고졸 · 물류센터 3년(계약직)", "지게차 운전기능사 · 1종 보통",
            "\"체력 하나는 자신 있습니다.\"", 30, 42),
        // 나이를 속인 미성년자의 이력서. 적힌 나이는 20세다(AgeData.minorClaimed).
        new Resume("A18_TEEN", "편의점 아르바이트 1년 · 전단지 배포", "POS · 손님 응대 · 언제든 근무 가능",
            "\"뭐든 금방 배웁니다.\"", 20, 20));

    /** 지금 언어의 이력서 표. */
    public static final List<Resume> ALL = Lang.list(KO, ResumeDataEn.ALL);

    public static Resume byId(String id) {
        return ALL.stream().filter(r -> r.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(id));
    }
}
