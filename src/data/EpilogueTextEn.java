package data;

import data.EpilogueText.Line;
import java.util.List;
import java.util.Map;
import model.Role;
import model.Tone;

/**
 * 90일 보고서 문장 표의 영어판. 키(진실 id·변주 id·역할·등급)와 순서는 EpilogueText 와 같다.
 * 지원자를 가리키는 성별 대명사는 쓰지 않는다. {boss} 는 영어 면접관 정체("store manager" 등)로 그대로 바뀐다.
 */
final class EpilogueTextEn {
    private EpilogueTextEn() {}

    private static Line l(String label, String text) { return new Line(label, text); }

    private record Pair(List<Line> mundane, List<Line> secret) {}

    private static final Map<String, Pair> HIRE = Map.ofEntries(
        Map.entry("C1_REAL_GENIUS", new Pair(
            List.of(l("Week 1", "Read the handover docs. Asked zero questions."),
                    l("Week 3", "Finished a deploy alone. Nobody noticed."),
                    l("Month 3", "Zero outages. Spoke up in a meeting once.")),
            List.of(l("D+3", "Never once looked at the window."),
                    l("D+40", "Missed observation entries: 0. Asked nothing."),
                    l("D+90", "The new hire said nothing, and we did not ask.")))),
        Map.entry("C2_AI_RESUME", new Pair(
            List.of(l("Week 1", "The self-introduction was perfect. Every sentence after it was awkward."),
                    l("Week 2", "Read a line from the cover letter, word for word, in a meeting."),
                    l("Week 6", "Answered a request for a query with \"I'll let the data speak.\"")),
            List.of(l("D+4", "The confidentiality pledge contained someone else's sentences."),
                    l("D+19", "A report contained sentences from another department."),
                    l("D+33", "Read a report they had written as if seeing it for the first time.")))),
        Map.entry("C3_DB_WRECKER", new Pair(
            List.of(l("Week 2", "\"Cleaned up\" the migration scripts."),
                    l("Week 3", "The production database did not exist for four hours."),
                    l("Week 6", "Sent an apology email instead of a resignation letter. No attachment.")),
            List.of(l("D+14", "\"Cleaned up\" the record retention script."),
                    l("D+27", "Four hours of containment records are blank."),
                    l("D+28", "What happened during those four hours was not recorded.")))),
        Map.entry("C4_NIGHT_FEAR", new Pair(
            List.of(l("Week 1", "Stocking and tossing expired items: flawless."),
                    l("Week 3", "2 a.m. Did not come out of the stockroom for 40 minutes."),
                    l("Week 5", "When a thief came in, the one who held the counter was the {boss}.")),
            List.of(l("D+5", "First night shift. Asked that the lights be left on."),
                    l("D+11", "Two gaps in the night patrol log."),
                    l("D+12", "Stated they were in the back of the storeroom at the time. The storeroom was locked.")))),
        Map.entry("C5_FRAUD_CRED", new Pair(
            List.of(l("Week 1", "The degree could not be entered into the HR system."),
                    l("Week 4", "Chaired a meeting, drawing on team lead experience. The meeting ran two hours."),
                    l("Week 7", "Proof of employment arrived. Two of the jobs overlapped in time.")),
            List.of(l("D+6", "Identity check: one document did not match."),
                    l("D+20", "Submitted proof of enrollment. That school has no such department."),
                    l("D+21", "The personnel file has been getting thinner since.")))),
        Map.entry("C6_BURNOUT", new Pair(
            List.of(l("Week 1", "Said \"I'm fine\" eleven times a day."),
                    l("Week 4", "Got the night shift schedule and stared at the same cell for an hour."),
                    l("Week 6", "Missed two days, then handed in a resignation.")),
            List.of(l("D+8", "Completed every training session. Facial expression not recorded."),
                    l("D+22", "Passed out for three hours during a shift."),
                    l("D+23", "Said \"I'm fine\" and asked to return to duty. Request denied.")))),
        Map.entry("C7_LEAKER", new Pair(
            List.of(l("Week 2", "Called the previous employer \"that agency\" every time it came up."),
                    l("Week 4", "Sent an internal price quote to a client."),
                    l("Week 5", "Said they thought sharing was part of the job.")),
            List.of(l("D+9", "The employee badge was scanned on a floor that is not in the access logs."),
                    l("D+18", "One document that left the building was recovered."),
                    l("D+19", "How many copies were made of the recovered document was not recorded.")))),
        Map.entry("C8_NO_GUILT_TRUE", new Pair(
            List.of(l("Week 1", "Got the most difficult customer. The customer apologized first."),
                    l("Month 3", "Expression never changed. Complaints: 0."),
                    l("D+90", "Has never laughed at a team dinner. Nobody has made an issue of it.")),
            List.of(l("D+12", "Carried out the first enforcement and had lunch on time."),
                    l("D+90", "Three disciplinary actions carried out. No emotions recorded."),
                    l("D+91", "Was the first to ask about next quarter's schedule.")))),
        Map.entry("C9_CRAFT_MASTER", new Pair(
            List.of(l("Week 2", "Dug out a rejected draft. The {boss} went with it."),
                    l("Week 6", "Moved the letters on the shop sign 2 millimeters apart. More customers came in."),
                    l("Month 3", "Named the color the {boss} hates before the {boss} could.")),
            List.of(l("D+30", "Redesigned the front company's logo in one day."),
                    l("D+44", "The unnumbered door now has a nameplate made by the new hire. Nobody finds this strange."),
                    l("D+90", "Upper management keeps looking at one of the new hire's drafts.")))),
        Map.entry("C10_COUNT_SAVANT", new Pair(
            List.of(l("Week 1", "Reconciled three years of inventory ledgers in one day."),
                    l("Month 3", "Inventory errors: 0. Dozed off, as you would after eight years of nights."),
                    l("D+90", "Counts the chairs before clocking out. Always right.")),
            List.of(l("D+12", "Cleared the purge queue without asking how many sheets were in it."),
                    l("D+55", "Duplicates out of 40,000 sheets: 0. Did not count."),
                    l("D+90", "Started counting something on their fingers, then stopped. Has not counted since.")))),
        Map.entry("C11_EMPTY_HONEST", new Pair(
            List.of(l("Week 1", "Said \"I don't know\" four times. It was true every time."),
                    l("Month 3", "No incidents. Nothing special either."),
                    l("D+90", "Still working here.")),
            List.of(l("D+7", "Marked the parts of the rulebook they did not understand and handed it back."),
                    l("D+90", "No anomalies. No ambitions either."),
                    l("D+91", "Signed the next contract too.")))),
        Map.entry("C12_DESPERATE", new Pair(
            List.of(l("Week 2", "Asked about health insurance and benefits again."),
                    l("Week 4", "Asked to swap a weekend shift. We swapped it."),
                    l("Month 6", "Finished the contract term. Said they would like to stay.")),
            List.of(l("D+15", "Checked the shift roster twice the day before payday."),
                    l("D+60", "Payroll inquiries: 2. Performance rating: average."),
                    l("D+90", "First to hand in the contract extension paperwork.")))),
        Map.entry("C13_DOUBLE_LIFE", new Pair(
            List.of(l("Week 2", "Looked tired every Monday."),
                    l("Week 5", "Confirmed to be working at a competitor."),
                    l("Week 6", "Promoted both companies' new products on the same day.")),
            List.of(l("D+10", "Carried two access badges."),
                    l("D+24", "The same name was also registered in another department."),
                    l("D+25", "Which department the new hire originally belonged to could not be confirmed.")))),
        Map.entry("C14_OVERQUALIFIED", new Pair(
            List.of(l("Week 2", "Finished all the work alone."),
                    l("Week 3", "Got bored. Took over part of the {boss}'s work."),
                    l("Month 3", "The {boss} asked the new hire for advice.")),
            List.of(l("D+20", "Followed the no-questions rule without asking a single question."),
                    l("D+35", "Wrote a report for upper management on someone else's behalf. The style was different."),
                    l("D+70", "Has been put forward as a candidate for the next interviewer.")))),
        Map.entry("C15_STUBBORN", new Pair(
            List.of(l("Week 1", "Pointed out a clause in the employment contract and got it fixed."),
                    l("Week 5", "Answered the {boss}'s weekend message on Monday."),
                    l("Month 3", "The {boss} left work on time for the first time.")),
            List.of(l("D+9", "Refused an order that broke the rules. The rules were changed."),
                    l("D+31", "Printed out the changed rules and had them signed."),
                    l("D+90", "Every document bearing the new hire's signature is still valid.")))),
        Map.entry("C16_MINOR_ID", new Pair(
            List.of(l("Week 1", "Quick with customers. Said a copy of the ID would come next week."),
                    l("Week 3", "At payroll registration, the ID details did not match. It was a family member's ID."),
                    l("Week 4", "The police called about the borrowed ID. The contract was ended.")),
            List.of(l("D+7", "The face did not match the badge photo."),
                    l("D+21", "The date of birth on the badge belonged to a family member. Actual age: seventeen."),
                    l("D+22", "Contract terminated. Badge recovered.")))),
        Map.entry("C16_MINOR", new Pair(
            List.of(l("Week 1", "Quick with customers. Asked not to be scheduled on weekday daytimes."),
                    l("Week 3", "The parents came to the store. Seventeen years old."),
                    l("Week 4", "There was no parental consent form, so the contract was ended.")),
            List.of(l("D+7", "Never once answered a weekday daytime call."),
                    l("D+21", "A guardian contacted the agency. Actual age: seventeen."),
                    l("D+22", "Contract terminated.")))));

    private static final Map<String, String[]> ELSEWHERE = Map.ofEntries(
        Map.entry("C1_REAL_GENIUS", new String[] {"Keeps pushing commits to an open-source repository. It has more users now.",
            "Commits keep showing up in an outside repository. Contents unreadable."}),
        Map.entry("C2_AI_RESUME", new String[] {"Gave the same self-introduction in another company's interview. Got the job.",
            "The same sentences turned up in three applications to other agencies."}),
        Map.entry("C3_DB_WRECKER", new String[] {"Got production database access at another company. That company is hiring now.",
            "Hired by another agency's records archive. Four hours of its records are now blank."}),
        Map.entry("C4_NIGHT_FEAR", new String[] {"Working at a cafe, days only. Sleeps with the lights on.",
            "Joined another place on day shifts. Turned down night assignments twice."}),
        Map.entry("C5_FRAUD_CRED", new String[] {"Joined another company as a team lead. There is no team.",
            "Papers rejected in another agency's background check. Same reason as ours."}),
        Map.entry("C6_BURNOUT", new String[] {"Took a month off, apparently. The last message ended with \"I'm fine.\"",
            "On leave. The reason field says 'fine.'"}),
        Map.entry("C7_LEAKER", new String[] {"Became an adviser to another research lab. That lab's files showed up on an online forum.",
            "A post they wrote elsewhere mentions which floor your agency is on. It is wrong."}),
        Map.entry("C8_NO_GUILT_TRUE", new String[] {"Went back to HR at a large company. Same expression.",
            "Carrying out disciplinary actions in another department. Does not remember your agency."}),
        Map.entry("C9_CRAFT_MASTER", new String[] {"Works at a small sign shop. Every sign on that street has changed.",
            "A nameplate they made hangs on another agency's door. No number."}),
        Map.entry("C10_COUNT_SAVANT", new String[] {"Became night supervisor at another warehouse. Inventory errors: 0.",
            "Works in another purge unit. Says they do not count the sheets."}),
        Map.entry("C11_EMPTY_HONEST", new String[] {"Started day shifts at a convenience store. Three months, no incidents.",
            "Signed a contract somewhere else. Nothing unusual."}),
        Map.entry("C12_DESPERATE", new String[] {"Working at a restaurant nearby. Made it to six months.",
            "Asked about pay twice at the new place, apparently. Still working there."}),
        Map.entry("C13_DOUBLE_LIFE", new String[] {"Went full-time at the competitor. Posted about your interview on social media.",
            "A photo of an unnumbered door went up on their account, then came down."}),
        Map.entry("C14_OVERQUALIFIED", new String[] {"Started teaching a course. The students are interviewers.",
            "Became an interviewer at another agency. One who asks no questions."}),
        Map.entry("C15_STUBBORN", new String[] {"Fixed the employment contract at another one-person company. The founder said thanks.",
            "One line of another agency's rules changed because of them."}),
        Map.entry("C16_MINOR_ID", new String[] {"Got work at another shop with the same ID. Found out within a week.",
            "Rejected in another agency's background check: the date of birth did not match."}),
        Map.entry("C16_MINOR", new String[] {"Works weekends only at a snack bar near school. Put down the real age this time.",
            "Rejected in another agency's background check: the date of birth did not match."}));

    private static final List<String> SUCCESS_MUNDANE = List.of(
        "Doing the same job at a competitor. Twice the salary.",
        "Did what your company couldn't. It made the news.",
        "Became a branch manager in the same line of work.",
        "Became key staff within three months at the other place they had applied to.");
    private static final List<String> SUCCESS_SECRET = List.of(
        "Took on the same work at another agency. That agency has no incidents.",
        "Doing the same work at a rival front company. Twice the salary.",
        "Their way of working went into another department's standard procedures. Source not credited.");

    static final String KNOWS_TAIL = "Also made outside inquiries about your job posting.";

    private static final Map<String, Line[]> QUIRK = Map.of(
        "D1_IS_AI", new Line[] {l("Week 4", "Classified the pay stub as training data."),
            l("D+17", "Said events after their cutoff could not be recorded.")},
        "D2_PAST", new Line[] {l("Week 4", "Said, \"I kept the ledgers for this district in a past life, too.\" The ledgers were right."),
            l("D+17", "Calls this place \"the magistrate's office.\" Nobody has corrected it.")},
        "D3_OBJECT", new Line[] {l("Week 4", "Left an unlabeled bottle in the locker. Nobody has opened it."),
            l("D+17", "A key from the new hire's pocket fit the unnumbered door.")},
        "D4_KNOWS", new Line[] {l("Week 4", "Asked where the third-floor storeroom is. The building has two floors."),
            l("D+17", "Went straight to the third floor on day one. The third floor is not on the floor plans.")},
        "D5_COUNTS", new Line[] {l("Week 4", "Reports the number of chairs every morning. Nobody asked."),
            l("D+17", "Counted the ceiling lights and reported one extra. Under review.")},
        "D6_SINGS", new Line[] {l("Week 4", "Turned the customer greeting into a song. Complaints: 1. Compliments: 2."),
            l("D+17", "Ended a work report with a song. The recorder wrote down the lyrics.")},
        "D7_NONAME", new Line[] {l("Week 4", "Answers the phone with a name that is not on the name tag."),
            l("D+17", "HR records list two names. Both valid.")},
        "D8_FUTURE", new Line[] {l("Week 4", "Wrote 2031 on the year-end tax forms."),
            l("D+17", "The report dated 2031 was not sent back.")});

    private static final Line[] BROKEN = {
        l("Week 5", "Stopped talking when the interview came up. One counseling record."),
        l("D+16", "Flagged for a repeat psychological evaluation. Reason: interview records.")};
    private static final Line[] ANGRY = {
        l("Week 2", "In every meeting, asked what a question was for before answering it."),
        l("D+13", "Demanded grounds in a meeting with a superior. The meeting record is one line long.")};

    private static final List<Line> REFUSED_MUNDANE = List.of(
        l("Week 1", "The day after the offer, turned the job down."),
        l("", "\"I don't want to stay long at a place like this.\""),
        l("Week 2", "The job was posted again. With one more requirement."));
    private static final List<Line> REFUSED_SECRET = List.of(
        l("D+1", "Offer declined. Part of the interview record was quoted in the reason field."),
        l("D+2", "\"I don't want to stay long at a place like this.\""),
        l("D+3", "Reposted. 3 applicants. Same interviewer."));

    private static final List<String> WRITTEN_MUNDANE = List.of("Week 1", "Week 4", "Month 3");
    private static final List<String> WRITTEN_SECRET = List.of("D+7", "D+30", "D+90");

    private static final Map<Role, List<List<String>>> COMMON_HIRE = Map.of(
        Role.TRAP, List.of(
            List.of("Looked just like the resume in the first week.", "Once given the work on the resume, everything stalled.",
                "In the end, someone else redid that work from scratch."),
            List.of("First-week evaluation matched the resume.", "On the day the duties on the resume were assigned, the records went blank.",
                "Every record the new hire handled is under review.")),
        Role.GEM, List.of(
            List.of("Did not stand out. Answered only what was asked.", "Whatever was handed over was quietly done.",
                "Nobody says that position needs someone anymore."),
            List.of("Nothing to note. Never questioned an order.", "Incidents in the assigned area: 0.",
                "Still in that post. Nothing to report.")),
        Role.BASE, List.of(
            List.of("Did the work given, as much as was given.", "Late once, one mistake. Brought up both before anyone else did.",
                "Nothing special happened."),
            List.of("No issues during the adjustment period.", "One minor procedural violation. Self-reported.",
                "Rating: average. Still employed.")));
    private static final Map<Role, String[]> COMMON_ELSEWHERE = Map.of(
        Role.TRAP, new String[] {"Got hired somewhere else with the same resume.",
            "The same work history turned up in an application to another agency."},
        Role.GEM, new String[] {"Doing similar work somewhere else. Quietly good at it, people say.",
            "Took on the same work at another agency. No incidents reported."},
        Role.BASE, new String[] {"Got a job somewhere else and is doing fine.", "Signed a contract somewhere else. Nothing unusual."});

    private static int idx(Tone tone) { return tone == Tone.MUNDANE ? 0 : 1; }

    static List<Line> written(List<String> notes, Role role, Tone tone) {
        var texts = notes.size() == 3 ? notes : COMMON_HIRE.get(role).get(idx(tone));
        var labels = tone == Tone.MUNDANE ? WRITTEN_MUNDANE : WRITTEN_SECRET;
        var out = new java.util.ArrayList<Line>();
        for (int i = 0; i < 3; i++) out.add(l(labels.get(i), texts.get(i)));
        return List.copyOf(out);
    }

    static String writtenElsewhere(String note, Role role, Tone tone) {
        return note == null || note.isBlank() ? COMMON_ELSEWHERE.get(role)[idx(tone)] : note;
    }

    static List<Line> hire(String truthId, Tone tone, String boss) {
        var pair = HIRE.get(truthId);
        var lines = tone == Tone.MUNDANE ? pair.mundane() : pair.secret();
        return lines.stream().map(x -> l(x.label(), x.text().replace("{boss}", boss))).toList();
    }

    static List<Line> refused(Tone tone) { return tone == Tone.MUNDANE ? REFUSED_MUNDANE : REFUSED_SECRET; }
    static Line broken(Tone tone) { return BROKEN[idx(tone)]; }
    static Line angry(Tone tone) { return ANGRY[idx(tone)]; }
    static Line quirk(String quirkId, Tone tone) { return QUIRK.get(quirkId)[idx(tone)]; }
    static String elsewhere(String truthId, Tone tone) { return ELSEWHERE.get(truthId)[idx(tone)]; }
    static List<String> success(Tone tone) { return tone == Tone.MUNDANE ? SUCCESS_MUNDANE : SUCCESS_SECRET; }

    static String gradeComment(String grade) {
        return switch (grade) {
            case "S" -> "Nothing happened. Our best result yet.";
            case "A" -> "Lost one person, kept one.";
            case "B" -> "It was fine. Fine has a cost too.";
            case "C" -> "A decision was made. The grounds were thin.";
            case "D" -> "What was hidden could have been found in the interview.";
            default -> "One of the three resume lines was true.";
        };
    }
}
