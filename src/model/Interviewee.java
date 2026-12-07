package model;

/**
 * 지원자 한 명의 불변 프로필. 가변 상태는 core.InterviewSession 이 갖는다.
 * age 는 이력서와 화면에 적힌 나이, realAge 는 실제 나이다. 나이를 속인 미성년자만 둘이 다르다.
 */
public record Interviewee(String code, String name, int age, Gender gender, Resume resume, Trait trait, HiddenTruth truth,
                          Quirk quirkOrNull, Role role, int realAge) {
    public Interviewee(String code, String name, int age, Gender gender, Resume resume, Trait trait, HiddenTruth truth,
                       Quirk quirkOrNull, Role role) {
        this(code, name, age, gender, resume, trait, truth, quirkOrNull, role, age);
    }

    public boolean hasQuirk(String id) { return quirkOrNull != null && quirkOrNull.id().equals(id); }
    /** 대화창의 이름표. 영어 이름은 이름(first name)만 쓴다. */
    public String speaker() { return Lang.en() ? NamePool.given(name) : name; }
    /** 화면의 이름과 나이: "강태윤  33세", "Emily Carter, 33". */
    public String nameAge() { return Lang.en() ? name + ", " + age : name + "  " + age + "세"; }

    /** 나이를 속인 미성년자(실제 18세 미만). */
    public boolean minor() { return realAge < 18; }

    /** 표의 이력서로 나갈 때의 모습. 모델이 쓸 때만 붙인 60–70대 나이는 이력서의 나이 범위로 되돌린다. */
    public Interviewee asTable() {
        if (age >= resume.minAge() && age <= resume.maxAge()) return this;
        int fixed = Math.max(resume.minAge(), Math.min(resume.maxAge(), age));
        return new Interviewee(code, name, fixed, gender, resume, trait, truth, quirkOrNull, role, fixed);
    }
}
