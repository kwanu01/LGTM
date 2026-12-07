package data;

import java.util.List;
import java.util.Set;
import model.Scenario;
import model.Tone;

/**
 * 배경 13종의 영어판(2026-12-07 사용자 선택: 내용은 그대로 옮기고 미국식 철자, 나라는 정하지 않는다).
 * id·순서·말투·진짜 필요(realNeed)는 한국어판과 같다. org·role·interviewerIdentity 는 관사 없는 소문자 명사구다.
 * 공고 요구 조건은 한 줄 36자 안이다(100칸 창의 오른쪽 칸).
 */
final class ScenarioDataEn {
    private ScenarioDataEn() {}

    static final List<Scenario> ALL = List.of(
        s("CVS_NIGHT", Tone.MUNDANE, "24-hour convenience store", "night clerk",
            List.of("Works the night shift alone", "POS and inventory", "Liable for lost items"),
            "NIGHT_ALONE", "someone who doesn't fall apart alone at 3 a.m.",
            "The store manager stands at the register the whole interview. Customers come in twice.", "store manager"),
        s("STARTUP_BE", Tone.MUNDANE, "pre-Series A startup", "backend developer",
            List.of("3+ years of Java", "Can do full stack", "Paid in equity"),
            "SHIP_ALONE", "someone who ships alone without breaking anything",
            "Three desks in a coworking space. The CEO clears away an instant ramen packet.", "CEO"),
        s("DESIGN_STUDIO", Tone.MUNDANE, "5-person design studio", "junior designer",
            List.of("3 portfolio pieces", "Branding experience", "In it for the long haul"),
            "READ_TASTE", "someone who can read the owner's taste",
            "Rejected drafts are taped to the wall. The owner keeps looking at one of them.", "owner"),
        s("SOLO_FIRST", Tone.MUNDANE, "one-person company", "first employee",
            List.of("Admin, taxes, coding, design", "6 days a week", "No office"),
            "HOLD_FOUNDER", "someone who can put up with a solo founder and nag them",
            "The interview is at a window seat in a cafe. The founder closes the laptop and apologizes.", "founder"),
        s("CRISIS_PR", Tone.MUNDANE, "corporate crisis response team", "new hire",
            List.of("On call before dawn", "Writing apology statements", "Confidentiality"),
            "LIE_FACE", "someone who can lie with a straight face",
            "Three reporters stand outside the meeting room's glass wall.", "team lead"),
        s("CHICKEN", Tone.MUNDANE, "chicken restaurant", "floor staff",
            List.of("Weekend nights", "6 months or longer", "Dealing with customers"),
            "ENDURE", "someone who sticks it out for 6 months",
            "The owner holds the interview in front of the fryer. The oil is loud.", "owner"),
        s("GAME_QA", Tone.MUNDANE, "game company", "contract QA tester",
            List.of("Reproducing bugs", "OK with repetitive work", "OK with overtime"),
            "REPEAT", "someone who can reproduce the same bug 300 times",
            "40 monitors all show the same screen.", "QA lead"),
        s("FACTORY", Tone.MUNDANE, "logistics center", "night shift lead",
            List.of("Forklift", "Managing a crew of 20", "Stamina"),
            "COUNT_NIGHT", "someone who doesn't get the numbers wrong at night",
            "A forklift horn goes off every 4 seconds. The interviewer pretends not to hear it.", "site manager"),
        s("OBSERVE_3", Tone.SECRET, "Sector 3 night observation room", "log keeper",
            List.of("12-hour night shifts, alone", "No questions", "Follows regulations"),
            "NO_QUESTIONS", "someone who doesn't talk about what they saw",
            "The observation room door only opens from the inside. No windows, just a scale marked on the wall.",
            "supervising officer"),
        s("ERASE_TEAM", Tone.SECRET, "memory erasure team", "junior agent",
            List.of("No hand tremors", "Knows the ethics code", "Kept secret from family"),
            "NO_GUILT", "someone who doesn't carry guilt into the next day",
            "On the interviewer's desk: three documents and a pack of wet wipes.", "HR officer"),
        s("CONTAIN", Tone.SECRET, "anomaly containment unit", "night shift",
            List.of("Silence", "No talking to the entity", "Stamina"),
            "NO_ANSWER", "someone who doesn't answer when the entity talks",
            "Twice, something scratches at the wall in the next room. The interviewer pretends not to hear it.",
            "shift supervisor"),
        s("FRONT_CO", Tone.SECRET, "front-company startup", "marketing",
            List.of("Running social media", "Runs the real product too", "Comfortable with two sets of books"),
            "TWO_STORIES", "someone who can explain two companies at the same time",
            "The lobby has a startup logo. The door next to it has no number.", "CEO (according to the name tag, anyway)"),
        s("DATA_PURGE", Tone.SECRET, "late-night data cleansing unit", "contractor",
            List.of("Focus", "Remote OK", "Signature"),
            "NOT_COUNT", "someone who goes through 40,000 images without counting them",
            "Every monitor shows the same face, each one slightly different.", "overseer"));

    private static Scenario s(String id, Tone tone, String org, String role, List<String> posting, String need,
                              String needText, String room, String interviewer) {
        return new Scenario(id, tone, org, role, posting, Set.of(need), needText, room, interviewer);
    }
}
