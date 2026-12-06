package model;

import java.util.List;
import java.util.Set;

/**
 * 지원자의 숨은 진실. truthHint 는 프롬프트에 들어가는 한 문장, resumeIds 는 주장과 어긋나지 않는 이력서 후보.
 * 모델이 만든 진실은 id 가 "GEN_"으로 시작하고, 90일 보고서 문장(hireNotes 3줄, elsewhereNote)을 함께 갖는다.
 * 표의 진실은 두 칸이 비어 있고 보고서 문장을 EpilogueText 표에서 꺼낸다.
 */
public record HiddenTruth(String id, TruthKind kind, Set<String> tags, String tell, List<Probe> probes,
                          String confessLine, String truthHint, List<String> resumeIds,
                          List<String> hireNotes, String elsewhereNote) {
    public HiddenTruth {
        tags = Set.copyOf(tags);
        probes = List.copyOf(probes);
        resumeIds = List.copyOf(resumeIds);
        hireNotes = List.copyOf(hireNotes);
        elsewhereNote = elsewhereNote == null ? "" : elsewhereNote;
    }

    /** 표의 진실 (문서 02 §3). */
    public HiddenTruth(String id, TruthKind kind, Set<String> tags, String tell, List<Probe> probes,
                       String confessLine, String truthHint, List<String> resumeIds) {
        this(id, kind, tags, tell, probes, confessLine, truthHint, resumeIds, List.of(), "");
    }

    public static final String GENERATED = "GEN_";

    public boolean generated() { return id.startsWith(GENERATED); }
    /** 미리 써 둔 지원자 묶음(ai.Pack)에서 온 진실. 일터 사건을 묶음의 90일 이야기와 같게 정한다. */
    public boolean packed() { return id.startsWith(GENERATED + "PACK_"); }

    public boolean matches(Set<String> realNeed) {
        return tags.stream().anyMatch(realNeed::contains);
    }

    /** 사연에 기대는 진실. 미끼(BAIT)에 털어놓는다. 생성된 절박형 무난한 지원자도 여기에 든다. */
    public boolean emotional() { return id.equals("C6_BURNOUT") || id.endsWith("DESPERATE"); }

    public long liarCount() { return probes.stream().filter(Probe::liar).count(); }

    /** 나이를 속인 미성년자의 진실(C16_MINOR, C16_MINOR_ID, 생성된 GEN_TRAP_MINOR…). 첫 주장이 나이다. */
    public boolean minor() { return id.contains("_MINOR"); }

    /** 미성년자가 손위 형제의 신분증을 도용해 나이를 속였다. 들통나면 경찰 조사로 이어진다. */
    public boolean stolenId() { return id.endsWith("_MINOR_ID"); }
}
