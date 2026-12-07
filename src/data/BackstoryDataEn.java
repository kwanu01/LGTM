package data;

import java.util.List;

/**
 * 지원자 생성에 넣는 사연 씨앗의 영어판. 순서와 개수는 한국어판과 같아 같은 사람은 두 언어에서 같은 칸을 받는다.
 * 사정은 주어 없는 동사구로, 이전 일은 관사 없는 명사구로 쓴다.
 */
final class BackstoryDataEn {
    private BackstoryDataEn() {}

    static final List<String> TRAP_KINDS = List.of(
        "inflated the length of their experience several times over",
        "listed work they only assisted with as work they were in charge of",
        "wrote up a team's results as if they did it alone",
        "listed as a strength something they tried, failed at badly and quit",
        "the certification or training they listed isn't actually finished yet",
        "left their last job because of that very weakness",
        "the numbers in their listed achievements don't match reality",
        "has no plan to stay long and is waiting to hear back from somewhere else",
        "listed what they learned in a training course as work experience",
        "passed off someone else's portfolio or stories as their own");

    static final List<String> GEM_KINDS = List.of(
        "did bigger work than this but deliberately undersold it",
        "did the work at a family shop or their own small business, so it was awkward to put on a resume",
        "what they did during a gap (caregiving, volunteering, military service) is exactly the experience this job needs",
        "skills built in another field carry straight over to this job",
        "once handled a major incident alone at a former workplace",
        "isn't much of a talker and can't sell their own achievements",
        "a hobby they dug deep into turned into real skill",
        "went through the worst parts of this work in a failed business of their own",
        "doesn't make much of the awards or recognition they've received",
        "did the same work for a long time somewhere much rougher");

    static final List<String> BASE_HONEST_KINDS = List.of(
        "applied because it's close to home",
        "a first try at something unrelated to their major",
        "is weighing this against one other place",
        "is on leave from school and earning tuition",
        "is getting back to work after a few years off",
        "came on a former coworker's referral",
        "is looking for work that ends at a set time");

    static final List<String> BASE_DESPERATE_KINDS = List.of(
        "a family member's hospital bills are overdue",
        "has debts to pay off",
        "their last workplace suddenly closed",
        "is raising a child alone and needs living expenses fast",
        "just moved here and needs a job right away",
        "the family business is going under and they need to earn a living");

    static final List<String> CAREERS = List.of(
        "parcel loading and unloading", "tutoring center teaching assistant", "home care aide", "army NCO",
        "hotel front desk", "call center agent", "delivery driver", "factory production line",
        "library assistant", "wedding venue server", "photo studio assistant", "aquarium animal care assistant",
        "print shop", "dry cleaner", "gas station", "amusement park",
        "funeral home", "gym trainer", "flower shop", "woodworking shop", "family stall at a market", "ship's engine room",
        "veterinary assistant", "junior writer at a TV station", "esports tournament staff", "data entry",
        "university lab assistant", "contract job at a government office", "campground caretaker", "bakery factory");
}
