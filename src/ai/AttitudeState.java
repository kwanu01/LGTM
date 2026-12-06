package ai;

/** 지원자 태도. 수치는 Java(TensionModel)가 정하고, LLM은 결과만 받는다 (문서 02 §7-1). */
public enum AttitudeState {
    CALM("침착", "자세가 곧다. 시선이 흔들리지 않는다."),
    NERVOUS("긴장", "시선이 책상 위를 한 번 훑고 돌아온다."),
    PANIC("당황", "말이 끊긴 자리에서 숨소리가 들린다."),
    ANGRY("화남", "턱이 조금 올라간다. 목소리는 낮아진다."),
    BROKEN("무너짐", "표정이 한 번 무너지고, 아무것도 아닌 얼굴로 돌아온다.");

    /** 화면에 보이는 이름. 프롬프트와 JSON 에는 영어 이름(name())을 쓴다. */
    public final String label;
    /** 화면 지문 겸 프롬프트의 상태 설명. 수치는 넣지 않는다. */
    public final String stageLine;

    AttitudeState(String label, String stageLine) {
        this.label = label;
        this.stageLine = stageLine;
    }
}
