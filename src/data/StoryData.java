package data;

import java.util.List;
import model.Lang;
import model.Tone;

/**
 * 90일 이야기의 우연 사건과 시점 표시. 목록은 지금 언어의 것을 보여 준다(영어판은 StoryDataEn). 사건은 Java가 사람마다 하나씩 뽑아 모델에 넘기고, 모델은 그 사건을 이야기에 엮는다.
 * 같은 면접이라도 뽑힌 사건에 따라 90일이 갈린다.
 */
public final class StoryData {
    private StoryData() {}

    public static final List<String> MUNDANE_EVENTS = Lang.list(List.of(
        "팀장이 바뀌었다", "바로 옆에 경쟁 업체가 생겼다", "큰 거래처가 계약을 끊었다", "폭설로 사흘 동안 출근길이 막혔다",
        "손님이나 동료가 그를 칭찬하는 글을 남겼다", "전산 시스템이 하루 동안 멈췄다", "예정에 없던 대형 행사가 잡혔다",
        "동료 한 명이 갑자기 그만뒀다", "본사 점검이 예고 없이 나왔다", "일터가 다른 건물로 옮겼다", "신입 교육을 맡게 됐다",
        "독감이 돌아 절반이 결근했다", "대표가 지역 신문 인터뷰를 했다", "경쟁사에서 스카우트 제의가 왔다",
        "항의가 한 주에 몰렸다", "예산이 절반으로 깎였다", "회식 자리에서 대표가 즉석 포상을 약속했다",
        "장비 하나가 고장 나 수리에 2주가 걸렸다"), StoryDataEn.MUNDANE_EVENTS);

    public static final List<String> SECRET_EVENTS = Lang.list(List.of(
        "정전으로 기록이 4시간 비었다", "외부 감사관이 예고 없이 왔다", "출입 기록에 없는 사람이 한 명 늘었다",
        "봉인된 창 하나가 밤새 열려 있었다", "격리실 온도가 이틀 동안 2도 낮았다", "상부에서 보고서 양식이 바뀌었다",
        "같은 꿈을 꿨다는 직원이 셋 나왔다", "관측 장비가 하루 동안 같은 숫자만 기록했다", "전임자의 사물함이 다시 잠겨 있었다",
        "보안 등급 재심사가 있었다", "야간 교대 인원이 절반으로 줄었다", "회수 대상 목록에 이름 하나가 추가됐다",
        "복도의 시계가 모두 7분 늦었다", "다른 기관에서 협조 공문이 왔다", "지하 3층 엘리베이터가 멈췄다",
        "신원 확인 절차가 두 단계로 늘었다"), StoryDataEn.SECRET_EVENTS);

    public static List<String> events(Tone tone) { return tone == Tone.SECRET ? SECRET_EVENTS : MUNDANE_EVENTS; }

    /** 채용자 6줄의 시점. 영어판의 일상 배경은 Week 1–Month 3, 기밀 배경은 같은 D+ 표시다. */
    public static List<String> hireLabels(Tone tone) {
        if (Lang.en() && tone != Tone.SECRET) return StoryDataEn.HIRE_LABELS;
        return tone == Tone.SECRET ? List.of("D+7", "D+14", "D+30", "D+45", "D+60", "D+90")
                                   : List.of("1주차", "2주차", "4주차", "6주차", "2개월", "3개월");
    }

    /** 탈락자 3줄의 시점. */
    public static List<String> elsewhereLabels(Tone tone) {
        if (Lang.en() && tone != Tone.SECRET) return StoryDataEn.ELSEWHERE_LABELS;
        return tone == Tone.SECRET ? List.of("D+30", "D+60", "D+90") : List.of("1개월", "2개월", "3개월");
    }
}
