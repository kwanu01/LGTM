package model;

import java.util.List;
import java.util.Set;

/** 배경 하나. posting 은 공고문 요구조건 3개, realNeed 는 화면에 나오지 않는 진짜 필요. */
public record Scenario(String id, Tone tone, String org, String role, List<String> posting, Set<String> realNeed,
                       String realNeedText, String roomLine, String interviewerIdentity) {
    public Scenario {
        posting = List.copyOf(posting);
        realNeed = Set.copyOf(realNeed);
    }

    public String title() { return org + " " + role; }

    /** 보고서를 쓰는 사람. "대기업 위기대응팀"의 "위기대응팀장"처럼 직함이 조직 이름의 끝말로 시작하면 그 말을 한 번만 쓴다. */
    public String writer() {
        int cut = org.lastIndexOf(' ');
        String last = org.substring(cut + 1);
        return interviewerIdentity.startsWith(last) ? (cut < 0 ? "" : org.substring(0, cut + 1)) + interviewerIdentity
                                                    : org + " " + interviewerIdentity;
    }
}
