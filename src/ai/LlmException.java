package ai;

/** LLM 호출 실패. 호출부는 이 예외를 잡아 대체 대사로 넘어간다. 게임은 예외로 멈추지 않는다. */
public class LlmException extends Exception {
    private static final long serialVersionUID = 1L;
    private final boolean unreachable;

    public LlmException(String message, Throwable cause, boolean unreachable) {
        super(message, cause);
        this.unreachable = unreachable;
    }

    /** 연결 자체가 안 되는 경우. 이때는 기본 대사 모드로 전환한다. */
    public boolean unreachable() { return unreachable; }
}
