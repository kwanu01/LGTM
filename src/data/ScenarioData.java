package data;

import java.util.List;
import java.util.Set;
import model.Lang;
import model.Scenario;
import model.Tone;

/** 배경 13종 (문서 01 §9-1). 영어판은 ScenarioDataEn 이고, ALL 은 지금 언어의 목록을 보여 준다. */
public final class ScenarioData {
    private ScenarioData() {}

    private static final List<Scenario> KO = List.of(
        s("CVS_NIGHT", Tone.MUNDANE, "24시 편의점", "야간 전담",
            List.of("야간 단독 근무", "POS·재고 관리", "분실물 책임"),
            "NIGHT_ALONE", "새벽 3시에 혼자 있어도 무너지지 않는 사람",
            "점장은 면접 내내 계산대에 서 있다. 손님이 두 번 왔다.", "점장"),
        s("STARTUP_BE", Tone.MUNDANE, "시리즈 프리A 스타트업", "백엔드 개발자",
            List.of("Java 3년 이상", "풀스택 가능", "지분으로 보상"),
            "SHIP_ALONE", "사고 없이 혼자 배포하는 사람",
            "공유 오피스 3인석. 대표가 라면 봉지를 치운다.", "대표"),
        s("DESIGN_STUDIO", Tone.MUNDANE, "5인 디자인 스튜디오", "주니어 디자이너",
            List.of("포트폴리오 3점", "브랜딩 경험", "장기 근무"),
            "READ_TASTE", "대표의 취향을 읽는 사람",
            "벽에 기각된 시안이 테이프로 붙어 있다. 대표는 그중 하나를 계속 본다.", "대표"),
        s("SOLO_FIRST", Tone.MUNDANE, "1인 법인", "첫 직원",
            List.of("행정·세무·개발·디자인", "주 6일", "사무실 없음"),
            "HOLD_FOUNDER", "혼자인 대표를 견디고 잔소리할 사람",
            "면접 장소는 카페 창가. 대표가 노트북을 닫고 미안하다고 한다.", "대표"),
        s("CRISIS_PR", Tone.MUNDANE, "대기업 위기대응팀", "신입",
            List.of("새벽 호출", "사과문 작성", "비밀유지"),
            "LIE_FACE", "표정 없이 거짓말하는 사람",
            "회의실 유리벽 밖으로 취재진 3명이 서 있다.", "위기대응팀장"),
        s("CHICKEN", Tone.MUNDANE, "치킨집", "홀 담당",
            List.of("주말 야간", "6개월 이상", "손님 응대"),
            "ENDURE", "6개월을 버티는 사람",
            "사장은 튀김기 앞에서 면접을 본다. 기름 소리가 크다.", "사장"),
        s("GAME_QA", Tone.MUNDANE, "게임사", "QA 계약직",
            List.of("버그 재현", "단순 반복 업무 가능", "야근 가능"),
            "REPEAT", "같은 버그를 300번 재현하는 사람",
            "모니터 40대에 같은 화면이 떠 있다.", "QA 파트장"),
        s("FACTORY", Tone.MUNDANE, "물류센터", "야간 반장",
            List.of("지게차", "인력 20명 관리", "체력"),
            "COUNT_NIGHT", "밤에 숫자를 틀리지 않는 사람",
            "지게차 경적이 4초마다 울린다. 면접관은 안 들리는 척한다.", "센터장"),
        s("OBSERVE_3", Tone.SECRET, "제3구역 야간 관측실", "관측 기록원",
            List.of("야간 12시간 단독", "질문 금지", "규정 준수"),
            "NO_QUESTIONS", "본 것을 말하지 않는 사람",
            "관측실 문은 안쪽에서만 열린다. 창은 없고, 벽에 눈금이 있다.", "관리관"),
        s("ERASE_TEAM", Tone.SECRET, "기억 소거팀", "말단 요원",
            List.of("손 떨림 없음", "윤리 규정 숙지", "가족에게 비밀"),
            "NO_GUILT", "죄책감을 다음 날로 넘기지 않는 사람",
            "면접관 책상에 서류 3장과 물티슈가 있다.", "소거팀 인사 담당"),
        s("CONTAIN", Tone.SECRET, "비정상 개체 격리반", "야간 교대",
            List.of("침묵", "개체와 대화 금지", "체력"),
            "NO_ANSWER", "개체의 말에 대답하지 않는 사람",
            "옆방에서 두 번, 벽을 긁는 소리가 난다. 면접관은 듣지 않은 척한다.", "교대 책임자"),
        s("FRONT_CO", Tone.SECRET, "대외 위장 스타트업", "마케팅",
            List.of("SNS 운영", "실제 서비스도 운영", "이중 장부 이해"),
            "TWO_STORIES", "두 개의 회사를 동시에 설명하는 사람",
            "로비에 스타트업 로고가 있고, 그 옆 문에는 번호가 없다.", "대표(명찰에만 그렇게 적혀 있다)"),
        s("DATA_PURGE", Tone.SECRET, "심야 데이터 정제반", "계약직",
            List.of("집중력", "재택 가능", "서명"),
            "NOT_COUNT", "4만 장을 세지 않고 넘기는 사람",
            "모니터마다 같은 얼굴이 조금씩 다르게 떠 있다.", "감독관"));

    public static final List<Scenario> ALL = Lang.list(KO, ScenarioDataEn.ALL);

    private static Scenario s(String id, Tone tone, String org, String role, List<String> posting, String need,
                              String needText, String room, String interviewer) {
        return new Scenario(id, tone, org, role, posting, Set.of(need), needText, room, interviewer);
    }

    public static Scenario byId(String id) {
        return ALL.stream().filter(s -> s.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException(id));
    }
}
