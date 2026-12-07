package core;

import model.Lang;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

/** 누적 기록: 채용 횟수와 등급 분포. 게임을 끝낼 때 터미널에 한 줄 남긴다. */
public final class RunStats {
    private int rounds;
    private final Map<Grade, Integer> grades = new EnumMap<>(Grade.class);

    public void add(Selection s) {
        rounds++;
        grades.merge(s.grade(), 1, Integer::sum);
    }

    public int rounds() { return rounds; }

    public String summary() {
        if (rounds == 0) return "";
        String spread = grades.entrySet().stream()
            .map(e -> e.getKey() + " " + e.getValue()).collect(Collectors.joining(", "));
        return Lang.en() ? rounds + (rounds == 1 ? " hire (" : " hires (") + spread + ")"
                               : "채용 " + rounds + "회 (" + spread + ")";
    }
}
