package ui;

import java.util.ArrayList;
import java.util.List;
import model.Lang;

/** 대화창: 지문·발화·안내를 쌓고, 화면에는 마지막 N줄만 보인다. */
final class DialoguePane {
    enum Kind { STAGE, APPLICANT, PLAYER, NOTICE }

    record Entry(Kind kind, String speaker, String text) {}

    /** 화면에 그릴 한 줄. */
    record Line(String text, Style style) {}

    static final int LABEL = 10;

    /** 면접관(플레이어) 줄의 머리. */
    static String playerLabel() { return Lang.t("면접관 >", "You >"); }
    private static final int KEEP = 200;

    private final List<Entry> entries = new ArrayList<>();

    void add(Kind kind, String speaker, String text) {
        entries.add(new Entry(kind, speaker, text == null ? "" : text));
        if (entries.size() > KEEP) entries.removeFirst();
    }

    void clear() { entries.clear(); }

    /** 폭에 맞춰 줄을 나누고 마지막 rows 줄을 돌려준다. thinking 이면 맨 끝에 말줄임 한 줄. */
    List<Line> lines(int width, int rows, String thinkingName) {
        var out = new ArrayList<Line>();
        int body = Math.max(8, width - LABEL);
        for (var e : entries) {
            switch (e.kind()) {
                case STAGE -> {
                    for (String s : ConsoleCells.wrapDialogue(e.text(), Math.max(8, width - 2)))
                        out.add(new Line("  " + s, Style.DIM));
                }
                case NOTICE -> out.add(new Line("- " + e.text(), Style.DIM));
                case APPLICANT, PLAYER -> {
                    String label = e.kind() == Kind.PLAYER ? playerLabel() : e.speaker();
                    var wrapped = ConsoleCells.wrapDialogue(e.text(), body);
                    for (int i = 0; i < wrapped.size(); i++) {
                        String head = i == 0 ? padLabel(label) : " ".repeat(LABEL);
                        out.add(new Line(head + wrapped.get(i), Style.PLAIN));
                    }
                }
            }
        }
        if (thinkingName != null) out.add(new Line(padLabel(thinkingName) + "...", Style.DIM));
        int from = Math.max(0, out.size() - rows);
        return out.subList(from, out.size());
    }

    static String padLabel(String label) {
        String fit = ConsoleCells.clip(label, LABEL - 1);
        return fit + " ".repeat(LABEL - ConsoleCells.width(fit));
    }
}
