package data;

import java.util.List;
import model.Resume;

/**
 * 영어판 표면 이력서. ResumeData 와 같은 id·순서·나이 폭이고, 나라를 정하지 않으므로 나라·자격증 이름은 일반적인 말로 바꿨다.
 * 줄마다 36자 안(100칸 창의 오른쪽 칸)이다. 부풀린 이력의 거짓 주장 질문 단어가 소문자 그대로 이력서에 들어 있어야 한다(IntervieweeFactory.hasHandle).
 * A18 은 나이를 속인 미성년자의 이력서이고, 영어판에 적힌 나이는 19세다(AgeData.minorClaimed).
 */
final class ResumeDataEn {
    private ResumeDataEn() {}

    static final List<Resume> ALL = List.of(
        new Resume("A1_AI", "No experience, BBA graduate", "Office cert, SQL cert, IT (written)",
            "\"I let the data do the talking.\"", 24, 29),
        new Resume("A2_BLOW", "Co-founder (6 mo), consulting intern", "C++, Java, Python, Rust, Go",
            "\"I prove it with numbers.\"", 26, 31),
        new Resume("A3_MUTE", "Dropout (math), 3 yrs solo projects", "C, assembly, reverse engineering",
            "(self-introduction left blank)", 24, 30),
        new Resume("A4_WRECK", "Ex-backend dev, logistics app, 4 yrs", "Java/Spring, MySQL, AWS",
            "\"Every mistake goes on the record.\"", 29, 35),
        new Resume("A5_GAP", "4-year gap after college, odd jobs", "Excel, Word, driver's license",
            "\"I'll explain the gap in person.\"", 27, 33),
        new Resume("A6_JOBHOP", "7 companies, longest stay 11 months", "General marketing, performance ads",
            "\"Change makes me stronger.\"", 29, 36),
        new Resume("A7_BIGCO", "Ex-team lead, large corp, 12 yrs", "People management, budgets, reports",
            "\"I want somewhere small now.\"", 39, 45),
        new Resume("A8_ABROAD", "Overseas degree, 2 internships", "Bilingual, data analysis",
            "\"I bring a global perspective.\"", 25, 31),
        new Resume("A9_FAILED2", "Solo business 3 yrs (closed twice)", "Tax, admin, design, dev (all alone)",
            "\"Failure is an asset.\"", 30, 40),
        new Resume("A10_CERTS", "Community college, 7 yrs freelance", "12 certs, mostly the written part",
            "\"I never stop learning.\"", 30, 38),
        new Resume("A11_SENIOR", "PhD, 14 yrs at a gov't research lab", "27 papers, statistics",
            "\"I want to see the front line.\"", 41, 45),
        new Resume("A12_NEW", "No experience, 3 leaves of absence", "PC building, 3,000 hours of games",
            "\"I learn fast.\"", 21, 27),
        new Resume("A13_NIGHT", "Night store clerk 2 yrs, temp loader", "POS, inventory, can work alone",
            "\"I focus better when it's quiet.\"", 23, 30),
        new Resume("A14_LEAD", "BBA, ex-team lead at a mid-size firm", "Project management, 7 yrs hands-on",
            "\"Let my results speak.\"", 33, 41),
        new Resume("A15_STEADY", "Ex-supermarket mgr, hotel night desk", "Stamina, handles stress, can drive",
            "\"I want to stay in one place long.\"", 30, 38),
        new Resume("A16_CRAFT", "Design diploma, 5 yrs at a sign shop", "3 portfolio pieces, branding",
            "\"I'll stay for the long haul.\"", 27, 35),
        new Resume("A17_COUNT", "HS grad, 3 yrs warehouse (contract)", "Forklift license, driver's license",
            "\"If nothing else, I have stamina.\"", 30, 42),
        // 나이를 속인 미성년자의 이력서. 영어판에 적힌 나이는 19세다.
        new Resume("A18_TEEN", "Convenience store job 1 yr, flyers", "POS, customers, available anytime",
            "\"I pick anything up fast.\"", 19, 19));
}
