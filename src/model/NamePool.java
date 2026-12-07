package model;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** 지원자 이름 풀 (문서 02 §5). 같은 라운드 중복과 잘 알려진 실존 인물 이름을 거른다. */
public final class NamePool {
    private static final List<String> SURNAMES = List.of(
        "김", "이", "박", "최", "정", "강", "조", "윤", "장", "임", "한", "오",
        "서", "신", "권", "황", "안", "송", "전", "홍", "유", "고", "문", "손");
    private static final List<String> MALE = List.of(
        "도윤", "준혁", "지호", "민재", "예준", "시우", "주원", "건우", "우진", "태호", "현우", "지훈",
        "승민", "규민", "영재", "상훈", "정우", "무겁");
    private static final List<String> FEMALE = List.of(
        "서연", "하윤", "은채", "수아", "채원", "가은", "하나", "초롱", "다은", "윤서", "서영", "지안",
        "하린", "유나");
    /** 남녀 모두 쓰는 이름. 어느 쪽에서도 뽑힌다. */
    private static final List<String> EITHER = List.of("미르", "다온", "보람", "한별", "늘", "새벽");
    /**
     * 영어판 이름(2026-12-07 사용자 선택): 여러 배경의 영어권 이름. 성은 여러 지역에서 온 것을 섞고,
     * 이름은 남·여·공용으로 나눈다. 같은 면접 안에서 이름(first name)이 겹치지 않는다.
     */
    private static final List<String> SURNAMES_EN = List.of(
        "Carter", "Okafor", "Shah", "Lee", "Nguyen", "Garcia", "Patel", "Rossi", "Cohen", "Murphy", "Novak", "Haddad",
        "Mendoza", "Brooks", "Kowalski", "Fischer", "Tanaka", "Silva", "Mensah", "Walsh", "Hughes", "Reyes", "Bennett",
        "Park", "Ali", "Morales", "Byrne", "Adeyemi");
    private static final List<String> MALE_EN = List.of(
        "Daniel", "Marcus", "Ethan", "Omar", "Lucas", "Mateo", "Samuel", "Theo", "Raj", "Kwame", "Felix", "Owen",
        "Isaac", "Noah", "Jamal", "Leo", "Arjun", "Hugo");
    private static final List<String> FEMALE_EN = List.of(
        "Emily", "Priya", "Hannah", "Grace", "Sofia", "Amara", "Chloe", "Nadia", "Maya", "Leah", "Zoe", "Aisha",
        "Clara", "Mei", "Rosa", "Ivy", "Nora", "Elena");
    private static final List<String> EITHER_EN = List.of("Jordan", "Alex", "Riley", "Sam", "Casey", "Morgan");
    /** 영어 풀에서 만들어질 수 있는 잘 알려진 실존 인물 이름. */
    private static final Set<String> BANNED_EN = Set.of(
        "Sofia Reyes", "Hugo Silva", "Leo Rossi", "Raj Patel", "Daniel Kim", "Alex Morgan", "Noah Cohen", "Owen Hughes",
        "Grace Park", "Sam Walsh");
    /** 영어 이름의 꼴: 이름과 성 두 낱말. 하이픈과 아포스트로피를 받는다("Mary-Jane", "O'Brien"). */
    private static final java.util.regex.Pattern NAME_EN =
        java.util.regex.Pattern.compile("[A-Z][a-z]*(?:['-][A-Z]?[a-z]+)* [A-Z][a-z]*(?:['-][A-Z]?[a-z]+)*");
    /** 영어 이름의 최대 글자 수. 면접 화면 왼쪽 칸의 "이름, 나이" 줄에 들어가야 한다. */
    public static final int NAME_EN_MAX = 20;

    /** 풀에서 만들어질 수 있는 유명인 이름. */
    private static final Set<String> BANNED = Set.of(
        "김우진", "이현우", "김지훈", "정지훈", "이지훈", "박지훈", "서지훈", "이하나", "김채원", "김가은",
        "박보람", "송하윤", "김영재", "김민재", "조현우", "유승민", "김상훈", "김건우", "이승민", "주원",
        "신유나", "김서영");

    private NamePool() {}

    /** 모델이 지은 이름 검사: 한글 2–4자(영어판은 이름과 성 두 낱말, 20자 이내), 잘 알려진 실존 인물 이름이 아님. */
    public static boolean allowed(String name) {
        if (name == null) return false;
        if (Lang.en())
            return name.length() <= NAME_EN_MAX && NAME_EN.matcher(name).matches() && !BANNED_EN.contains(name);
        return name.matches("[가-힣]{2,4}") && !BANNED.contains(name);
    }

    /** 성을 뺀 이름. 대화 기록에서 헷갈리지 않게 한 면접 안에서는 이 부분이 겹치지 않아야 한다. */
    public static String given(String name) {
        int space = name.indexOf(' ');
        if (space > 0) return name.substring(0, space);     // 영어 이름: 이름(first name)
        return name.length() <= 2 ? name : name.substring(1);
    }

    /** 사람마다 정해 둔 성별에 맞는 이름을 뽑는다. */
    public static List<String> draw(List<Gender> genders, Random r) {
        // 성이 달라도 이름이 같으면 대화 기록에서 헷갈리므로 이름(given)도 겹치지 않게 한다.
        var givenUsed = new HashSet<String>();
        var out = new java.util.ArrayList<String>();
        boolean en = Lang.en();
        for (Gender g : genders) {
            var pool = new java.util.ArrayList<>(en ? (g == Gender.FEMALE ? FEMALE_EN : MALE_EN) : (g == Gender.FEMALE ? FEMALE : MALE));
            pool.addAll(en ? EITHER_EN : EITHER);
            var surnames = en ? SURNAMES_EN : SURNAMES;
            while (true) {
                String given = pool.get(r.nextInt(pool.size()));
                String surname = surnames.get(r.nextInt(surnames.size()));
                String name = en ? given + " " + surname : surname + given;
                if ((en ? BANNED_EN : BANNED).contains(name) || givenUsed.contains(given)) continue;
                givenUsed.add(given);
                out.add(name);
                break;
            }
        }
        return out;
    }
}
