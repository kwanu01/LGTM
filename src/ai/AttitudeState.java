package ai;

import model.Lang;

/** 지원자 태도. 수치는 Java(TensionModel)가 정하고, LLM은 결과만 받는다 (문서 02 §7-1). */
public enum AttitudeState {
    CALM("침착", "자세가 곧다. 시선이 흔들리지 않는다.", "Calm", "Sits up straight. Eyes steady."),
    NERVOUS("긴장", "시선이 책상 위를 한 번 훑고 돌아온다.", "Nervous", "Eyes sweep across the desk once and come back."),
    PANIC("당황", "말이 끊긴 자리에서 숨소리가 들린다.", "Flustered", "In the pause, you can hear breathing."),
    ANGRY("화남", "턱이 조금 올라간다. 목소리는 낮아진다.", "Angry", "The chin lifts a little. The voice drops."),
    BROKEN("무너짐", "표정이 한 번 무너지고, 아무것도 아닌 얼굴로 돌아온다.", "Broken",
        "The face falls apart for a moment, then goes back to nothing.");

    private final String label, stageLine, enLabel, enStageLine;

    AttitudeState(String label, String stageLine, String enLabel, String enStageLine) {
        this.label = label;
        this.stageLine = stageLine;
        this.enLabel = enLabel;
        this.enStageLine = enStageLine;
    }

    /** 이름. 화면에는 띄우지 않는다. 프롬프트와 JSON 에는 영어 이름(name())을 쓴다. */
    public String label() { return Lang.t(label, enLabel); }

    /** 화면 지문 겸 프롬프트의 상태 설명. 수치는 넣지 않는다. */
    public String stageLine() { return Lang.t(stageLine, enStageLine); }
}
