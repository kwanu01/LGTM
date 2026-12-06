package ai;

/**
 * 면접 기법으로 본 질문의 성격. 판정 유형(MoveType)과 따로 매긴다.
 * 지원자 지시와 면접관 평가에 쓰인다. 우선순위 ILLEGAL > FOLLOW_UP > BEHAVIORAL > OTHER.
 */
public enum QuestionKind {
    ILLEGAL("위법 소지 질문"), FOLLOW_UP("꼬리질문"), BEHAVIORAL("경험 질문"), OTHER("그 밖의 질문");

    public final String label;

    QuestionKind(String label) { this.label = label; }
}
