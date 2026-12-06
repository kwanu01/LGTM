package ai;

import java.util.EnumMap;
import java.util.Map;

/** 모델이 죽어도 게임이 도는 대체 대사 5종 (문서 02 §8-8). */
public final class CannedLines {
    private CannedLines() {}

    private static final Map<AttitudeState, String> LINES = new EnumMap<>(Map.of(
        AttitudeState.CALM, "네, 그 부분은 제가 말씀드릴 수 있습니다.",
        AttitudeState.NERVOUS, "그게… 잠깐만 생각해 보겠습니다.",
        AttitudeState.PANIC, "죄송합니다, 제가 좀…",
        AttitudeState.ANGRY, "그 질문에는 답하고 싶지 않습니다.",
        AttitudeState.BROKEN, "제가… 사실은 그게 아닙니다."));

    public static String line(AttitudeState state) { return LINES.get(state); }
}
