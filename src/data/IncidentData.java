package data;

import core.GameConfig;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import model.Incident;
import model.Interviewee;
import model.Lang;
import model.Role;
import model.Scenario;

/**
 * 일터마다 다른 사건. 배경마다 셋이다: 부풀린 이력이 일으키는 법 문제, 숨은 적임자가 막아 내는 일, 무난한 지원자의 작은 실수.
 * 채용자의 우연 사건 줄은 절반은 이 표, 절반은 일반 사건(StoryData)이다.
 * 청소년에게 술·담배를 팔면 영업정지 처분을 받을 수 있고, 위조·도용 신분증에 속은 것이 확인되면 면제될 수 있다.
 * 처분 기간이나 금액은 바뀌어 왔으므로 문장에 넣지 않는다.
 */
public final class IncidentData {
    private IncidentData() {}

    private static Incident bad(String text, String label) { return new Incident(Role.TRAP, text, label, true); }
    private static Incident good(String text) { return new Incident(Role.GEM, text, "", false); }
    private static Incident slip(String text) { return new Incident(Role.BASE, text, "", false); }

    public static final Map<String, List<Incident>> BY_SCENARIO = Map.ofEntries(
        Map.entry("CVS_NIGHT", List.of(
            bad("새벽에 나이를 속인 청소년 손님에게 신분증을 제대로 보지 않고 담배를 팔았다가 단속에 걸려, 가게가 영업정지 처분을 받는다.",
                "청소년 담배 판매로 가게 영업정지"),
            good("새벽에 형의 신분증을 내민 고등학생 손님을 사진과 얼굴로 알아보고 담배를 팔지 않고 돌려보낸다. 점주가 그 일을 근무 일지에 적는다."),
            slip("새벽 택배 접수에서 송장 번호를 한 자리 잘못 적어, 다음 날 손님이 다시 찾아온다."))),
        Map.entry("CHICKEN", List.of(
            bad("교복을 벗고 온 고등학생 손님들에게 신분증을 확인하지 않고 맥주를 내줬다가 신고가 들어가, 가게가 영업정지 처분을 받는다.",
                "청소년 술 판매로 가게 영업정지"),
            good("단체 손님 한 명이 내민 신분증의 사진이 다른 사람인 것을 알아보고, 그 테이블에는 술 대신 음료만 낸다."),
            slip("배달 주문과 홀 주문이 겹친 저녁, 한 테이블의 음식을 30분 늦게 낸다."))),
        Map.entry("GAME_QA", List.of(
            bad("보안 서약을 어기고 출시 전 게임 화면을 개인 SNS에 올렸다가 유출로 번져, 회사가 경찰에 수사를 의뢰한다.",
                "출시 전 화면 유출로 경찰 수사"),
            good("다른 사람이 지나친 결제 화면에서 금액이 두 번 빠져나가는 버그를 재현 순서까지 적어, 출시 전에 막는다."),
            slip("테스트 기기 충전기를 잃어버려 반나절 동안 한 기종을 돌리지 못한다."))),
        Map.entry("STARTUP_BE", List.of(
            bad("운영 서버의 고객 데이터를 개인 노트북에 내려받았다가 그 파일이 밖으로 새어 나가, 회사가 개인정보 유출 신고를 하고 조사를 받는다.",
                "고객 개인정보 유출로 회사 조사"),
            good("새벽 장애 알림을 받고 혼자 원인을 찾아 30분 만에 서비스를 되살린다."),
            slip("배포 전에 테스트 하나를 빼먹어, 다음 날 아침 작은 화면 오류가 고객 문의로 들어온다."))),
        Map.entry("DESIGN_STUDIO", List.of(
            bad("사용 허락을 받지 않은 유료 글꼴로 고객사 포스터를 만들었다가 글꼴 회사의 내용증명을 받고, 스튜디오가 합의금을 낸다.",
                "글꼴 저작권 침해로 합의금"),
            good("고객사가 보낸 참고 이미지가 남의 작품을 베낀 것임을 알아보고 시안을 새로 그려, 분쟁을 막는다."),
            slip("인쇄소에 넘긴 파일의 색 설정을 잘못 둬 포스터 색이 탁하게 나온다."))),
        Map.entry("SOLO_FIRST", List.of(
            bad("세금계산서 발행 기한을 넘기고도 대표에게 말하지 않아, 회사가 세무서에서 가산세를 통보받는다.",
                "세금계산서 지연으로 가산세"),
            good("대표가 놓친 계약서에서 대금 지급일이 빠진 것을 찾아내, 서명 전에 고쳐 받는다."),
            slip("거래처 메일에 다른 거래처의 견적서를 잘못 붙였다가 바로 사과 메일을 보낸다."))),
        Map.entry("CRISIS_PR", List.of(
            bad("확인하지 않은 사고 수치를 보도자료에 넣어 배포했다가, 언론중재위원회에 정정 보도 청구가 들어온다.",
                "보도자료 오류로 정정 보도 청구"),
            good("사고 현장 사진의 날짜가 다른 날인 것을 알아보고 배포 직전에 보도자료를 멈춘다."),
            slip("기자 문의 전화를 받고 담당자 연결을 놓쳐 한 시간 뒤에 다시 전화를 건다."))),
        Map.entry("FACTORY", List.of(
            bad("지게차 작업 구역 통제를 건너뛰게 했다가 작업자가 다쳐, 센터가 노동청의 산업안전 감독을 받는다.",
                "작업자 부상으로 산업안전 감독"),
            good("새벽에 재고 수량이 장부와 37개 다른 것을 찾아내 다음 날 오배송을 막는다."),
            slip("인수인계 메모에서 입고 한 건을 빠뜨려 아침 조가 30분 늦게 시작한다."))),
        Map.entry("OBSERVE_3", List.of(
            bad("관측 기록의 시각을 나중에 고쳐 적었다가 감사에서 기록 위조로 적발돼, 관측실이 감찰 조사를 받는다.",
                "관측 기록 위조로 감찰 조사"),
            good("다른 기록원이 놓친 3초짜리 신호를 원본 기록에서 찾아내 보고한다."),
            slip("교대 일지에 서명을 빠뜨려 다음 날 확인 요청을 받는다."))),
        Map.entry("ERASE_TEAM", List.of(
            bad("소거 대상자 명단을 개인 휴대폰으로 찍었다가 보안 점검에 걸려, 팀 전체가 감찰 조사를 받는다.",
                "대상자 명단 촬영으로 감찰 조사"),
            good("소거 직전, 서류의 작은 차이로 대상자가 다른 사람이라는 것을 알아보고 작전을 멈춘다."),
            slip("소거 장비 배터리를 챙기지 않아 출동이 20분 늦어진다."))),
        Map.entry("CONTAIN", List.of(
            bad("격리실 잠금 점검을 건너뛰고 서명만 했다가 개체가 복도로 나오는 일이 생겨, 격리반이 감찰 조사를 받는다.",
                "잠금 점검 누락으로 감찰 조사"),
            good("격리실 온도가 0.4도 오른 것을 보고 먼저 보고해 개체 이탈을 막는다."),
            slip("교대 인계 때 먹이 공급 시각을 잘못 전해 다음 조가 다시 확인한다."))),
        Map.entry("FRONT_CO", List.of(
            bad("위장 회사 광고에 기관 내부 사진을 실수로 올렸다가 지웠지만, 기관이 유출 조사를 벌인다.",
                "내부 사진 노출로 유출 조사"),
            good("투자자인 척 접근한 외부 기자의 질문을 알아보고 위장이 들통나기 전에 대화를 끊는다."),
            slip("광고비 집행 보고서의 숫자 하나를 잘못 옮겨 다시 쓴다."))),
        Map.entry("DATA_PURGE", List.of(
            bad("지워야 할 기록의 사본을 남겼다가 보안 감사에서 적발돼, 정제반 전체가 감찰 조사를 받는다.",
                "삭제 기록 사본으로 감찰 조사"),
            good("삭제 목록에 섞여 들어간 무관한 시민 기록 12건을 찾아내 지우지 않고 되돌린다."),
            slip("정제 작업 로그 저장을 잊어 한 구간을 다시 돌린다."))));

    /** 지금 언어의 일터 사건 표(영어판은 IncidentDataEn). 배경·역할·순서가 같아 두 언어에서 같은 사건을 고른다. */
    public static Map<String, List<Incident>> byScenario() { return Lang.en() ? IncidentDataEn.BY_SCENARIO : BY_SCENARIO; }

    /**
     * 채용자가 겪는 일터 사건. INCIDENT_CHANCE 확률로 역할에 맞는 사건 하나, 아니면 empty.
     * 이름·배경·판 번호로 정하므로 같은 채용은 늘 같다. 등급과 이야기가 같은 사건을 본다.
     */
    public static Optional<Incident> pick(Interviewee who, Scenario s, int roundNo) {
        var list = byScenario().get(s.id());
        if (list == null) return Optional.empty();
        var r = new Random(Objects.hash(who.name(), s.id(), roundNo, "incident"));
        if (r.nextDouble() >= GameConfig.INCIDENT_CHANCE) return Optional.empty();
        return list.stream().filter(i -> i.role() == who.role()).findFirst();
    }
}
