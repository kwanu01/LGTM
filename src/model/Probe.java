package model;

import java.util.List;

/** 이력서 주장 하나와 그 진실. liar 이면 찌를 때 모순, 아니면 진가가 드러난다. */
public record Probe(String claim, String truth, boolean liar, List<String> triggerWords, String tagLabel) {
    public Probe {
        triggerWords = List.copyOf(triggerWords);
    }

    /** 문장에 들어 있는 trigger 단어 수. 영문은 대소문자를 가리지 않는다. */
    public int hits(String text) {
        String t = text.toLowerCase();
        int n = 0;
        for (String w : triggerWords) if (t.contains(w.toLowerCase())) n++;
        return n;
    }
}
