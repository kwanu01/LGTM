package model;

/**
 * 지원자가 맡는 역할. 면접 화면에는 드러내지 않고, 90일 보고서와 면접 복기에서 이 이름으로 밝힌다.
 * 한 면접의 구성은 Mix 가 정한다(기본은 한 명씩).
 */
public enum Role {
    /** 이력서는 이 자리에 딱 맞아 보이지만 주장이 거짓이고, 숨긴 결함이 진짜 필요 조건을 배신한다. */
    TRAP("부풀린 이력", "Inflated resume"),
    /** 이력서는 초라하거나 엉뚱해 보이지만 캐물으면 진짜 필요 조건에 꼭 맞는다. */
    GEM("숨은 적임자", "Hidden fit"),
    /** 평범한 사람. 정직하거나, 돈·가족 사정으로 절박하다. */
    BASE("무난한 지원자", "Ordinary applicant");

    private final String label, en;

    Role(String label, String en) {
        this.label = label;
        this.en = en;
    }

    /** 보고서·면접 복기에 쓰는 이름. */
    public String label() { return Lang.t(label, en); }
}
