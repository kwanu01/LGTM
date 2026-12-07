package model;

import java.util.List;

/** 화면에 3줄로 뜨는 표면 이력서. 나이 범위는 이력서 내용과 어긋나지 않게 하기 위한 것. */
public record Resume(String id, String slot1Career, String slot2Skill, String slot3Pitch, int minAge, int maxAge) {
    public List<String> lines() { return List.of(slot1Career, slot2Skill, slot3Pitch); }

    /** 이력서 줄에 이 말이 있는가. 영어판은 낱말 경계를 본다(Lang.has). */
    public boolean mentions(String word) {
        return lines().stream().anyMatch(line -> Lang.en() ? Lang.has(line, word) : line.contains(word));
    }
}
