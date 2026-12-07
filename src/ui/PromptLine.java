package ui;

/** 맨 아래 입력 줄의 머리("면접관 > "). 입력 중인 글자는 터미널이 찍고, 이 줄은 커서가 놓일 칸을 정한다. */
final class PromptLine {
    private String label = "";
    private boolean active;

    void open(String label) {
        this.label = label;
        active = true;
    }

    void closeInput() { active = false; }

    boolean active() { return active; }

    /** width 칸 안에 들어가는 머리. */
    String text(int width) {
        return label.isEmpty() ? "" : ConsoleCells.clip(head(), width);
    }

    /** 입력 줄 안에서 커서가 놓일 칸(0부터). */
    int caret(int width) {
        return Math.min(width - 1, ConsoleCells.width(head()));
    }

    /** 면접관 줄은 대화창 이름표와 같은 폭으로 맞춰, 입력한 문장이 지원자 대사와 같은 칸에서 시작한다. */
    private String head() {
        return DialoguePane.playerLabel().equals(label) ? DialoguePane.padLabel(label) : label + " ";
    }
}
