package model;

import java.util.List;

/**
 * 모델이 쓴 90일 이야기. hire 는 채용자 6줄(시간 순), rejected 는 탈락자마다 3줄(면접 순서), comment 는 한 줄 평.
 * 시점 표시는 Java가 붙인다(StoryData).
 */
public record Story(List<String> hire, List<List<String>> rejected, String comment) {
    public Story {
        hire = List.copyOf(hire);
        rejected = rejected.stream().map(List::copyOf).toList();
        comment = comment == null ? "" : comment;
    }
}
