package model;

import core.GameConfig;
import data.ScenarioData;
import java.util.List;
import java.util.Random;

/**
 * 라운드마다 배경을 하나 배정한다. 1라운드는 일상 배경 전체에서 고르고, 직전 배경은 연속으로 나오지 않는다.
 * 게임을 새로 켜도 지난 게임의 첫 배경으로 시작하지 않도록 avoid 로 넘겨받는다.
 */
public final class ScenarioPool {
    private final List<Scenario> all;
    private String lastId;

    public ScenarioPool() { this(ScenarioData.ALL); }

    public ScenarioPool(List<Scenario> all) { this.all = List.copyOf(all); }

    /** avoid 는 첫 배정에서 피할 배경 id(지난 게임의 첫 배경). */
    public ScenarioPool(List<Scenario> all, String avoid) {
        this(all);
        this.lastId = avoid;
    }

    public Scenario pick(int roundNo, Random r) {
        List<Scenario> candidates;
        if (roundNo <= 1) {
            candidates = all.stream().filter(s -> s.tone() == Tone.MUNDANE).toList();
        } else {
            Tone tone = r.nextDouble() < GameConfig.secretChance(roundNo) ? Tone.SECRET : Tone.MUNDANE;
            candidates = all.stream().filter(s -> s.tone() == tone).toList();
        }
        var fresh = candidates.stream().filter(s -> !s.id().equals(lastId)).toList();
        if (fresh.isEmpty()) fresh = all.stream().filter(s -> !s.id().equals(lastId)).toList();
        Scenario chosen = fresh.get(r.nextInt(fresh.size()));
        lastId = chosen.id();
        // 목록은 만들 때의 언어로 굳어 있으므로, 고른 배경을 지금 언어의 것으로 바꿔 낸다.
        return ScenarioData.ALL.stream().filter(x -> x.id().equals(chosen.id())).findFirst().orElse(chosen);
    }
}
