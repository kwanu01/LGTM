package model;

/** 지원자 성별. 뼈대를 짤 때 Java가 정하고, 이름 표·지원자 생성·대사·90일 이야기 프롬프트와 얼굴 그림이 같은 값을 쓴다. */
public enum Gender {
    MALE("남성"), FEMALE("여성");

    private final String label;

    Gender(String label) { this.label = label; }

    public String label() { return label; }
}
