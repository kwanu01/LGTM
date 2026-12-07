package data;

import java.util.List;
import model.Interviewee;
import model.Lang;
import model.Role;

/**
 * 지원자 생성에 넣는 사연 씨앗. 목록은 지금 언어의 것을 보여 준다(영어판은 BackstoryDataEn). 같은 배경·같은 역할이라도 사람마다 다른 사연이 나오게, 숨긴 사정의 종류와 이전 일의 분야를 하나씩 정해 준다.
 * 진실 표(TruthData)는 역할·진위·태그의 뼈대로 그대로 쓰고, 이 표는 모델이 쓰는 내용의 방향만 정한다.
 */
public final class BackstoryData {
    private BackstoryData() {}

    /** 부풀린 이력: 거짓의 종류. 숨긴 결함은 그대로 진짜 필요 조건을 배신해야 한다. */
    public static final List<String> TRAP_KINDS = Lang.list(List.of(
        "경력 기간을 몇 배로 부풀렸다",
        "옆에서 보조만 한 일을 자기가 맡은 일로 적었다",
        "팀이 한 성과를 혼자 한 것처럼 적었다",
        "해 본 적은 있지만 크게 실패하고 그만둔 일을 잘하는 일로 적었다",
        "적어 둔 자격이나 교육 이수가 아직 끝나지 않았다",
        "직전 일터를 바로 그 약점 때문에 그만뒀다",
        "숫자로 적은 성과가 실제와 다르다",
        "이 일을 오래 할 생각이 없고 다른 곳의 연락을 기다린다",
        "학원에서 배운 것을 실무 경력처럼 적었다",
        "남의 포트폴리오나 경험담을 자기 것처럼 옮겼다"), BackstoryDataEn.TRAP_KINDS);

    /** 숨은 적임자: 숨은 강점의 종류. */
    public static final List<String> GEM_KINDS = Lang.list(List.of(
        "더 큰 일을 했지만 일부러 낮춰 적었다",
        "가족 가게나 자영업에서 한 일이라 이력서에 쓰기 애매했다",
        "공백기에 한 일(간병, 봉사, 군 복무)이 이 자리에 딱 맞는 경험이다",
        "다른 분야에서 쌓은 기술이 이 자리에 그대로 통한다",
        "예전 일터에서 큰 사고를 혼자 수습한 적이 있다",
        "말주변이 없어 성과를 내세우지 못한다",
        "취미로 깊이 파고든 것이 실력이 됐다",
        "실패한 창업에서 이 일의 밑바닥을 다 겪었다",
        "상을 받거나 인정받은 일을 대수롭지 않게 여긴다",
        "같은 일을 훨씬 거친 곳에서 오래 했다"), BackstoryDataEn.GEM_KINDS);

    /** 무난한 지원자(정직): 지원한 사정. */
    public static final List<String> BASE_HONEST_KINDS = Lang.list(List.of(
        "집이 가까워서 지원했다",
        "전공과 상관없는 첫 도전이다",
        "다른 곳 한 군데와 저울질하고 있다",
        "휴학 중이라 학비를 벌려고 한다",
        "몇 년 쉬다가 다시 일을 시작한다",
        "예전 동료의 소개로 왔다",
        "정해진 시간에 끝나는 일을 찾는다"), BackstoryDataEn.BASE_HONEST_KINDS);

    /** 무난한 지원자(절박): 숨긴 사정. */
    public static final List<String> BASE_DESPERATE_KINDS = Lang.list(List.of(
        "가족의 병원비가 밀려 있다",
        "갚아야 할 빚이 있다",
        "다니던 곳이 갑자기 문을 닫았다",
        "혼자 아이를 키우며 생활비가 급하다",
        "이사를 와서 당장 일자리가 필요하다",
        "집안의 가게가 기울어 생활비를 벌어야 한다"), BackstoryDataEn.BASE_DESPERATE_KINDS);

    /** 이전 일의 분야. 숨은 적임자와 무난한 지원자의 이력서 경력이 서로 다른 곳에서 나오게 한다. */
    public static final List<String> CAREERS = Lang.list(List.of(
        "택배 상하차", "학원 보조 강사", "요양보호사", "군 부사관", "호텔 프런트", "콜센터 상담", "배달", "공장 생산직",
        "도서관 사서 보조", "예식장 서빙", "사진관 보조", "수족관 사육 보조", "인쇄소", "세탁소", "주유소", "놀이공원",
        "장례식장", "체육관 트레이너", "꽃집", "목공방", "시장 가게 가업", "선박 기관실", "동물병원 보조",
        "방송국 막내 작가", "게임 대회 운영", "전산 입력", "대학 연구실 조교", "관공서 계약직", "캠핑장 관리", "제빵 공장"),
        BackstoryDataEn.CAREERS);

    /** 이 사람의 사정 종류. 이름과 입장 순서로 정하므로 다시 시도해도 같다. */
    public static String kind(Interviewee who) {
        var pool = switch (who.role()) {
            case TRAP -> TRAP_KINDS;
            case GEM -> GEM_KINDS;
            case BASE -> who.truth().emotional() ? BASE_DESPERATE_KINDS : BASE_HONEST_KINDS;
        };
        return pool.get(Math.floorMod(seed(who), pool.size()));
    }

    /** 이전 일의 분야. 부풀린 이력은 이 자리에 딱 맞아 보여야 하므로 정하지 않는다(empty 문자열). 60–70대는 그 나이에 맞는 표에서 고른다. */
    public static String career(Interviewee who) {
        if (who.role() == Role.TRAP) return "";
        var pool = who.age() >= AgeData.ELDER_MIN ? AgeData.ELDER_CAREERS : CAREERS;
        return pool.get(Math.floorMod(seed(who) * 31 + 7, pool.size()));
    }

    private static int seed(Interviewee who) { return (who.name() + who.code()).hashCode(); }
}
