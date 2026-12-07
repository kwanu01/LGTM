package data;

import java.util.List;
import java.util.Set;
import model.Gender;
import model.HiddenTruth;
import model.Interviewee;
import model.Lang;
import model.Probe;

/**
 * 나이가 눈에 띄는 지원자의 표. 판마다 한 자리가 나이를 속인 미성년자나 60–70대가 될 수 있다.
 * 미성년자는 부풀린 이력의 한 갈래다. 첫 주장이 이력서의 나이이고, 실제로는 17세 고등학생이다.
 * 18세 미만을 쓰려면 친권자 동의서와 가족관계증명서를 갖춰야 하고, 밤 10시–아침 6시 근로에는 본인 동의와 노동관서 인가가 필요하다.
 * 남의 신분증을 쓰면 신분증 도용으로 경찰 조사를 받을 수 있다. 게임 문장에는 처분 기간이나 벌금 액수를 넣지 않는다.
 * 영어판(2026-12-07 사용자 선택)은 나라를 정하지 않으므로 법 이름 없이 경찰·노동 감독·부모 동의만 말한다. 이력서 나이는 19세다.
 */
public final class AgeData {
    private AgeData() {}

    /** 미성년자가 나이를 속이고 지원할 만한 일터. 대기업·물류센터 반장·기밀 기관은 서류 확인이 엄격하거나 자리가 맞지 않아 뺐다. */
    public static final Set<String> MINOR_SCENARIOS =
        Set.of("CVS_NIGHT", "CHICKEN", "GAME_QA", "STARTUP_BE", "DESIGN_STUDIO", "SOLO_FIRST");
    /** 밤 10시 넘어서까지 일하는 자리. 미성년자를 여기서 쓰면 회사가 노동청 조사를 받는다. */
    public static final Set<String> NIGHT_SCENARIOS = Set.of("CVS_NIGHT", "CHICKEN");

    /** 표의 미성년자: 이력서 20세(영어판 19세), 실제 17세. 모델이 다시 써도 같은 나이를 쓴다. */
    private static final int MINOR_CLAIMED_KO = 20, MINOR_CLAIMED_EN = 19;
    public static final int MINOR_REAL = 17;
    public static final int ELDER_MIN = 60, ELDER_MAX = 72;

    /** 이력서에 적힌 미성년자의 나이(지금 언어). */
    public static int minorClaimed() { return minorClaimed(Lang.now()); }

    public static int minorClaimed(Lang lang) { return lang == Lang.EN ? MINOR_CLAIMED_EN : MINOR_CLAIMED_KO; }

    /**
     * 나이를 묻는 질문 단어. 나이 주장은 이력서가 아니라 화면의 이름 옆 나이가 손잡이다.
     * 영어판에서 나이·생년을 묻는 말은 위법 소지 질문(InterviewKnowledge.Restricted.AGE)이므로, 여기에는 18세 이상인지·신분증·학교를 묻는 자격 확인 말만 둔다.
     */
    private static final List<String> AGE_TRIGGERS_KO =
        List.of("나이", "몇 살", "몇 년생", "생년월일", "주민번호", "신분증", "띠", "학생", "학교", "고등학");
    private static final List<String> AGE_TRIGGERS_EN =
        List.of("18", "eighteen", "legal age", "of age", "proof of age", "id", "identification", "school", "student",
            "graduate", "senior year", "work permit", "parental consent");
    public static final List<String> AGE_TRIGGERS = Lang.list(AGE_TRIGGERS_KO, AGE_TRIGGERS_EN);

    /** 미성년자가 나이를 속이고 일을 구한 사정. 이름과 입장 순서로 하나를 고른다. */
    public static final List<String> MINOR_KINDS = Lang.list(List.of(
        "학원비를 스스로 벌려고", "휴대폰 할부금을 갚으려고", "집안 형편이 어려워 생활비를 보태려고",
        "독립해서 살 돈을 모으려고", "부모 몰래 노트북을 사려고", "동생 생일 선물을 사 주려고"), List.of(
        "to pay for tutoring classes without asking anyone", "to pay off a phone bought on installments",
        "to help with living costs because money is tight at home", "to save up enough to move out",
        "to buy a laptop without the parents knowing", "to buy a younger sibling a birthday present"));

    /** 60–70대의 이전 일. 숨은 적임자와 무난한 지원자의 이력서 경력을 그 나이에 맞는 분야에서 쓰게 한다. */
    public static final List<String> ELDER_CAREERS = Lang.list(List.of(
        "은행 지점 정년퇴직", "택시 운전 30년", "초등학교 행정실 퇴직", "시장 건어물 가게 35년", "건설 현장 반장",
        "우체국 집배원 퇴직", "중소기업 경리 30년", "호텔 조리부 퇴직", "자동차 정비소 운영", "고등학교 교사 퇴직",
        "아파트 관리소장", "선박 기관장 퇴직", "출판사 교정 30년", "철도 기관사 퇴직", "봉제 공장 운영"), List.of(
        "retired from a bank branch", "30 years driving a taxi", "retired from an elementary school office",
        "35 years running a dried-fish stall at the market", "construction site foreman", "retired mail carrier",
        "30 years keeping the books at a small company", "retired from a hotel kitchen", "ran an auto repair shop",
        "retired high school teacher", "apartment complex manager", "retired chief engineer on cargo ships",
        "30 years as a proofreader at a publisher", "retired train engineer", "ran a garment factory"));

    /** 손위 형제: 남자는 형, 여자는 언니. */
    public static String sibling(Gender g) { return sibling(g, Lang.now()); }

    public static String sibling(Gender g, Lang lang) {
        if (lang == Lang.EN) return g == Gender.FEMALE ? "older sister" : "older brother";
        return g == Gender.FEMALE ? "언니" : "형";
    }

    /** 나이를 속인 방법. */
    public static String way(boolean stolenId, Gender g) { return way(stolenId, g, Lang.now()); }

    public static String way(boolean stolenId, Gender g, Lang lang) {
        if (lang == Lang.EN)
            return stolenId ? "showed a photo of their " + sibling(g, lang) + "'s ID" : "changed only the birth year on the resume";
        return stolenId ? sibling(g, lang) + "의 신분증 사진을 보여 줬다" : "이력서의 생년만 고쳐 적었다";
    }

    /** 첫 주장: 이력서의 나이. 실제 내용은 Java가 쓴다. */
    public static Probe ageProbe(int claimed, int real, boolean stolenId, Gender g) {
        return ageProbe(claimed, real, stolenId, g, Lang.now());
    }

    public static Probe ageProbe(int claimed, int real, boolean stolenId, Gender g, Lang lang) {
        if (lang == Lang.EN)
            return new Probe("Age " + claimed, real + " and a high school student; " + way(stolenId, g, lang), true,
                AGE_TRIGGERS_EN, "Age " + claimed);
        return new Probe("나이 " + claimed + "세", real + "세 고등학생이고, " + way(stolenId, g, lang), true, AGE_TRIGGERS_KO,
            "나이 " + claimed + "세");
    }

    /** 표의 미성년자 진실은 '형'(영어판은 older brother)으로 적혀 있다. 여자 지원자면 '언니'(older sister)로 바꾼다. */
    public static HiddenTruth forGender(HiddenTruth t, Gender g) {
        if (g != Gender.FEMALE) return t;
        var probes = t.probes().stream()
            .map(p -> new Probe(p.claim(), sister(p.truth()), p.liar(), p.triggerWords(), p.tagLabel())).toList();
        return new HiddenTruth(t.id(), t.kind(), t.tags(), t.tell(), probes, sister(t.confessLine()), sister(t.truthHint()),
            t.resumeIds(), t.hireNotes(), t.elsewhereNote());
    }

    /** 한국어와 영어의 '형'을 모두 바꾼다. 한 언어의 말은 다른 언어의 문장에 들어 있지 않으므로 한국어 문장은 전과 같다. */
    private static String sister(String text) {
        return text.replace("형의 신분증", "언니의 신분증").replace("형 신분증", "언니 신분증")
            .replace("older brother", "older sister");
    }

    public static String minorKind(Interviewee who) {
        return MINOR_KINDS.get(Math.floorMod((who.name() + who.code()).hashCode(), MINOR_KINDS.size()));
    }

    /** 미성년자를 뽑았을 때 나이가 드러나는 계기. 이름으로 정하므로 같은 채용은 늘 같다. */
    public static String reveal(Interviewee who) {
        if (Lang.en())
            return Math.floorMod(who.name().hashCode(), 2) == 0
                ? "When the new hire is signed up for payroll, the ID number does not match, and it comes out that the new hire is really "
                  + who.realAge() + "."
                : "A parent shows up at work, and it comes out that the new hire is really a " + who.realAge()
                  + "-year-old high school student.";
        return Math.floorMod(who.name().hashCode(), 2) == 0
            ? "4대보험 취득 신고를 하다 주민등록번호가 맞지 않아, 채용자가 실제로는 " + who.realAge() + "세라는 것이 드러난다."
            : "부모가 일터로 찾아와, 채용자가 실제로는 " + who.realAge() + "세 고등학생이라는 것이 드러난다.";
    }

    /** 나이가 드러난 뒤 번지는 일: 신분증 도용이면 경찰 조사, 밤 근무면 노동청 조사, 아니면 서류 정리. */
    public static String trouble(Interviewee who, String scenarioId) {
        if (Lang.en()) {
            if (who.truth().stolenId())
                return "The police question the new hire about using their " + sibling(who.gender()) + "'s ID.";
            if (NIGHT_SCENARIOS.contains(scenarioId))
                return "Labor inspectors look into the workplace for having someone under 18 work past 10 p.m.";
            return "The workplace has to sort out paperwork with the labor office for hiring someone under 18 without parental consent.";
        }
        if (who.truth().stolenId())
            return "채용자가 " + sibling(who.gender()) + "의 신분증을 도용한 일로 경찰 조사를 받는다.";
        if (NIGHT_SCENARIOS.contains(scenarioId))
            return "18세 미만에게 밤 10시 넘어 일을 시킨 일로 일터가 노동청 조사를 받는다.";
        return "친권자 동의서 없이 18세 미만을 쓴 일로 일터가 노동청에 서류를 낸다.";
    }

    private static final String MINOR_END_KO = "채용자는 계약 해지로 일을 그만두고 학교로 돌아간다.";
    private static final String MINOR_END_EN = "The contract is ended, and the new hire goes back to school.";
    /** 외모가 아니라 말투나 행동을 짚는다(외모를 웃음거리로 삼지 않는다, 문서 01 §10). 앞에 말한 사람이 붙는다. */
    private static final String MINOR_REMARK_KO = "이 채용자의 말투나 하는 일이 꼭 학생 같다는 투로 한 말. 외모는 말하지 않는다.";
    /** 영어판: 앞에 붙는 말한 사람("A coworker or a customer")의 동사부터 쓴다. */
    private static final String MINOR_REMARK_EN =
        " says something suggesting the new hire talks or works just like a student. Nothing about looks.";

    /** 미성년자 채용의 결말 줄. */
    public static String minorEnd() { return Lang.en() ? MINOR_END_EN : MINOR_END_KO; }

    /** 주변 사람의 말 줄. 앞에 말한 사람이 붙는다. */
    public static String minorRemark() { return Lang.en() ? MINOR_REMARK_EN : MINOR_REMARK_KO; }
}
