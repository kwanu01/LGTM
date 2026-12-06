package ui;

/**
 * 화면 분할 계산. 틀은 창 전체를 채우고, 창 크기가 바뀌면 다시 계산한다.
 * 100×30보다 작으면 얼굴을 줄인 좁은 배치로 그린다(강제 종료하지 않는다). 커지면 늘어난 줄은 대화창이 쓴다.
 *
 * @param width   틀 전체 폭
 * @param height  틀 전체 높이
 * @param left    좌상(얼굴) 칸 폭
 * @param upper   상단 두 칸의 높이
 * @param dialogue 대화창 줄 수
 * @param narrow  좁은 배치 여부
 * @param marginLeft 창이 최소 크기보다 작을 때를 빼면 0
 * @param marginTop  창이 최소 크기보다 작을 때를 빼면 0
 */
record Layout(int width, int height, int left, int upper, int dialogue, boolean narrow,
              int marginLeft, int marginTop) {
    static final int BASE_WIDTH = 100, BASE_HEIGHT = 30;
    static final int MIN_WIDTH = 40, MIN_HEIGHT = 18;

    /**
     * 창의 마지막 열은 비워 둔다. 굴림체 같은 한글 글꼴은 세로선(│ ┐ ┘)의 획을 다음 칸 왼쪽 끝에 그리므로,
     * 오른쪽 테두리가 마지막 열에 있으면 그 획이 창 밖으로 잘린다.
     */
    static Layout fit(int cols, int rows) {
        boolean narrow = cols < BASE_WIDTH || rows < BASE_HEIGHT;
        int w = Math.max(MIN_WIDTH, cols - 1);
        int h = Math.max(MIN_HEIGHT, rows);
        int upper = narrow ? 8 : 11;
        int left = narrow ? Math.max(20, Math.min(30, w * 3 / 10)) : 43;
        int dialogue = Math.max(3, h - 6 - upper);
        return new Layout(w, upper + dialogue + 6, left, upper, dialogue, narrow, 0, 0);
    }

    int right() { return width - 3 - left; }

    int inner() { return width - 2; }
}
