package ai;

/** LLM이 돌려준 대사 한 줄과, 모델이 스스로 적은 상태(로그용). */
public record Reply(String line, AttitudeState claimedState) {}
