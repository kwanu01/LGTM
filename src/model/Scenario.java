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

    /** 머리줄·배정 화면의 이름. 영어판은 "24-hour convenience store, night clerk"처럼 쉼표로 잇는다. */
    public String title() { return english() ? capitalize(org) + ", " + role : org + " " + role; }

    /**
     * 보고서를 쓰는 사람. "대기업 위기대응팀"의 "위기대응팀장"처럼 직함이 조직 이름의 끝말로 시작하면 그 말을 한 번만 쓴다.
     * 영어판은 서명란처럼 "Store manager, 24-hour convenience store"로 쓴다.
     */
    public String writer() {
        if (english()) return capitalize(interviewerIdentity) + ", " + org;
        int cut = org.lastIndexOf(' ');
        String last = org.substring(cut + 1);
        return interviewerIdentity.startsWith(last) ? (cut < 0 ? "" : org.substring(0, cut + 1)) + interviewerIdentity
                                                    : org + " " + interviewerIdentity;
    }

    /** 영어판 배경인가. 언어 설정이 아니라 내용으로 가려, 어느 언어로 만든 배경이든 그 언어대로 쓴다. */
    private boolean english() { return org.chars().noneMatch(c -> c >= 0xAC00 && c <= 0xD7A3); }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
