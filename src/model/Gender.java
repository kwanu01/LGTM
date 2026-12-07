package model;

/** 지원자 성별. 뼈대를 짤 때 Java가 정하고, 이름 표·지원자 생성·대사·90일 이야기 프롬프트와 얼굴 그림이 같은 값을 쓴다. */
public enum Gender {
    MALE("남성", "male"), FEMALE("여성", "female");

    private final String label, en;

    Gender(String label, String en) {
        this.label = label;
        this.en = en;
    }

    public String label() { return Lang.t(label, en); }
}
