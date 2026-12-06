package model;

/** 말투·성격. styleText 는 프롬프트에 그대로 들어가는 행동 지침. */
public record Trait(String id, String label, String styleText, double pressureResist, int selfEsteem,
                    double talk, double warmth, String honorific) {}
