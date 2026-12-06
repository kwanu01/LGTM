package model;

/** 기괴 변주. promptLine 은 프롬프트에 그대로 들어간다. */
public record Quirk(String id, String promptLine, String revealCondition) {}
