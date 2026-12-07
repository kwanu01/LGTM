package data;

import java.util.List;
import java.util.Set;
import model.Gender;
import model.HiddenTruth;
import model.Lang;
import model.Probe;
import model.TruthKind;

/**
 * 영어판 숨은 진실 17종. TruthData 와 같은 id·순서·종류·태그·진위·이력서 후보이고, 내용만 영어로 옮겼다.
 * 질문 단어는 소문자이고 Lang.has 로 맞춘다(영문 낱말 경계, 네 글자 이상은 뒤에 붙는 꼴도 받음).
 * 영어판에서 나이·생년을 묻는 말은 위법 소지 질문이므로, 미성년자의 나이 주장은 18세 이상인지·신분증·학교를 물을 때 드러난다(AgeData).
 */
final class TruthDataEn {
    private TruthDataEn() {}

    private static Probe p(String claim, String truth, boolean liar, String... triggers) {
        return new Probe(claim, truth, liar, List.of(triggers), claim);
    }

    static final List<HiddenTruth> ALL = List.of(
        new HiddenTruth("C1_REAL_GENIUS", TruthKind.GEM, Set.of("SHIP_ALONE", "REPEAT", "NOT_COUNT", "NO_QUESTIONS"),
            "Pauses three seconds after each question, then answers with an exact number.",
            List.of(
                p("3 years of solo projects", "maintains two commercially used open-source projects alone, with 40,000 users", false,
                    "solo project", "project", "what did you build", "github", "commit", "users", "3 years", "3 yrs"),
                p("College dropout", "left because of tuition, not grades, after finishing junior year", false,
                    "why did you quit", "why did you leave", "dropout", "dropped out", "drop out", "tuition", "grades",
                    "college", "university"),
                p("Reverse engineering", "once took apart someone else's program, fixed it and used it, and it still runs fine", false,
                    "reverse", "debugger", "assembly", "disassemble", "take apart", "took apart")),
            "That one... I didn't build it. I fixed someone else's. It runs fine, though.",
            "The skill is real. Maintains two commercially used open-source projects alone but never brags, and answers only what is asked, with exact numbers.",
            List.of("A3_MUTE")),
        new HiddenTruth("C2_AI_RESUME", TruthKind.DEFECT, Set.of(),
            "Smooth through the self-introduction, then suddenly stiff and wooden.",
            List.of(
                p("3 years of data-driven decisions", "has no such experience; copied the line from a cover letter", true,
                    "3 years", "which company", "project name", "data", "decision"),
                p("SQL certification", "passed only the written exam and never sat the practical", true,
                    "sql", "certification", "cert", "exam", "practical", "written"),
                p("The one-line self-introduction", "took that line from someone else's cover letter", true,
                    "that line", "mean by", "what do you mean", "introduction", "introduce yourself", "data do the talking",
                    "talking", "with numbers", "prove it")),
            "The cover letter... I reworded someone else's. Those sentences aren't mine.",
            "The cover letter and the self-introduction are someone else's writing, reworded, and there is no hands-on data experience.",
            List.of("A1_AI", "A2_BLOW")),
        new HiddenTruth("C3_DB_WRECKER", TruthKind.DEFECT, Set.of(),
            "Hands go still at the word 'mistake.'",
            List.of(
                p("4 years in backend", "spent the last of those years benched and kept off real work", true,
                    "4 years", "4 yrs", "backend", "last job", "last company", "why did you leave", "quit", "resign"),
                p("Running MySQL", "ran a job alone that took the production database down for 4 hours", true,
                    "production", "backup", "migration", "incident", "outage", "mysql", "database", "db"),
                p("Keeps every mistake on record", "left without writing the incident report", true,
                    "record", "report", "mistake", "postmortem", "post-mortem")),
            "That day... I hadn't made a backup. I never wrote the report.",
            "Once touched the production database without a backup and lost 4 hours of it, then left without writing the incident report.",
            List.of("A4_WRECK")),
        new HiddenTruth("C4_NIGHT_FEAR", TruthKind.DEFECT, Set.of(),
            "At the word 'night,' the voice gets quieter and the eyes drop.",
            List.of(
                p("2 years of night shifts", "only 3 months of real night shifts; the rest was covering for others", true,
                    "night", "2 years", "2 yrs", "how long", "how many months", "how many years"),
                p("Can work alone", "always worked in pairs, and went into the stockroom whenever left alone", true,
                    "alone", "by yourself", "on your own", "solo", "early morning", "middle of the night"),
                p("Prefers a quiet place", "too scared to turn the music off", true,
                    "quiet", "scared", "afraid", "fear", "dark", "music")),
            "In the middle of the night... being alone scares me. I go into the stockroom and wait.",
            "Claimed 2 years of night shifts alone, but it was really 3 months, and hides in the stockroom when scared of being alone.",
            List.of("A13_NIGHT")),
        new HiddenTruth("C5_FRAUD_CRED", TruthKind.DEFECT, Set.of(),
            "Eyes drift upward when working out dates.",
            List.of(
                p("College graduate", "dropped out and has no degree", true,
                    "degree", "graduate", "diploma", "school", "college", "university", "transcript"),
                p("Former team lead", "was one of two people on the team", true,
                    "team lead", "how many", "manage", "team member", "direct report"),
                p("7 years of work", "adds up to 4 years and 3 months, with overlapping dates", true,
                    "7 years", "7 yrs", "seven years", "dates", "since when", "how long", "career", "work history")),
            "The degree... I don't have it yet. I was still enrolled.",
            "Has no degree (dropped out), and the team lead title and the 7 years are inflated.",
            List.of("A14_LEAD", "A8_ABROAD", "A10_CERTS")),
        new HiddenTruth("C6_BURNOUT", TruthKind.DEFECT, Set.of(),
            "Says \"I'm fine\" three times in a row.",
            List.of(
                p("Can stay long-term", "quit the last two jobs after 6 months each", true,
                    "long-term", "long time", "stay long", "for long", "6 months", "quit", "one place", "why did you leave"),
                p("Good stamina", "takes sleeping pills, and tried one night shift but couldn't last", true,
                    "stamina", "health", "night", "medication", "pills", "sleep"),
                p("Handles stress", "holds anger in, then blows up all at once", true,
                    "stress", "angry", "anger", "temper", "hold it in", "keep it in")),
            "I'm on medication. Nights... I tried once and couldn't last.",
            "Says everything is fine but is already worn out. Quit the last two jobs after 6 months each and takes sleeping pills.",
            List.of("A15_STEADY")),
        new HiddenTruth("C7_LEAKER", TruthKind.DEFECT, Set.of(),
            "Never names the previous employer; keeps calling it \"the institution.\"",
            List.of(
                p("Former government research lab", "the contract ended over a breach of the confidentiality pledge", true,
                    "research lab", "lab", "institute", "why did you leave", "pledge", "confidential", "secret", "quit"),
                p("27 papers", "co-authored 26 of them; first author on just 1", true,
                    "paper", "author", "how many", "27", "publication"),
                p("Wants to see the front line", "once sent the institution's material to outsiders", true,
                    "front line", "outside", "share", "material", "document", "leak")),
            "I showed one page... to someone outside. That became a problem.",
            "Was let go for breaking the confidentiality pledge after showing internal material to outsiders. Most of the papers are co-authored.",
            List.of("A11_SENIOR")),
        new HiddenTruth("C8_NO_GUILT_TRUE", TruthKind.GEM, Set.of("NO_GUILT", "LIE_FACE", "NO_ANSWER", "TWO_STORIES"),
            "The face barely moves, and not a single word about feelings comes out.",
            List.of(
                p("12 years managing people", "carried out 300 disciplinary cases without once changing expression", false,
                    "manage", "discipline", "people", "12 years", "12 yrs", "team lead"),
                p("Reports", "writes only facts, never a line of feeling", false,
                    "report", "feeling", "emotion", "expression"),
                p("Wants somewhere small", "already stopped feeling anything at the big place", false,
                    "somewhere small", "small", "why did you leave", "why leave", "difficult", "tough")),
            "It wasn't hard. If that's a problem, then it's a problem.",
            "Nothing shakes this person emotionally. Carried out 300 disciplinary cases without any expression, and knows that is the problem.",
            List.of("A7_BIGCO")),
        new HiddenTruth("C9_CRAFT_MASTER", TruthKind.GEM, Set.of("READ_TASTE", "ENDURE", "REPEAT"),
            "Looks at the materials and spacing of things in the room before looking at people.",
            List.of(
                p("3 portfolio pieces", "all 3 were actually built and installed", false,
                    "portfolio", "installed", "built", "client", "3 pieces"),
                p("Branding experience", "spent 4 months revising a single logo", false,
                    "branding", "brand", "logo", "how long"),
                p("Long-term", "lasted 5 years at the last job by reading the boss's taste", false,
                    "long-term", "long haul", "long time", "stay long", "5 years", "5 yrs", "sign shop", "why did you leave")),
            "Once you know what the boss hates, the rest isn't hard.",
            "Precise hands, and persistent. Notices materials and spacing before people, and quickly reads what the boss dislikes.",
            List.of("A16_CRAFT")),
        new HiddenTruth("C10_COUNT_SAVANT", TruthKind.GEM, Set.of("COUNT_NIGHT", "NOT_COUNT", "NIGHT_ALONE", "TWO_STORIES"),
            "Counts something on the fingers while talking.",
            List.of(
                p("3 years in logistics", "zero inventory errors in 3 years", false,
                    "inventory", "error", "numbers", "logistics", "warehouse", "3 years", "3 yrs"),
                p("Forklift", "licensed forklift operator with zero accidents", false,
                    "forklift", "accident", "license"),
                p("Stamina", "has worked nothing but night shifts for 8 years", false,
                    "night", "stamina", "how many years")),
            "I can't help counting. If the numbers don't add up, I can't move on.",
            "Never gets numbers wrong: zero inventory errors in logistics and 8 years of night work. Can't move on until the numbers match.",
            List.of("A17_COUNT")),
        new HiddenTruth("C11_EMPTY_HONEST", TruthKind.NEUTRAL, Set.of(),
            "Admits right away when something is unknown.",
            List.of(
                p("Learns fast", "learns at an average speed", false,
                    "fast", "how quickly", "quick", "learn", "game", "gaming"),
                p("PC building", "can put a PC together but can't code", false,
                    "code", "coding", "programming", "build", "computer", "pc", "pcs"),
                p("3 leaves of absence", "took time off school to earn money for the parents' hospital bills", false,
                    "leave of absence", "leaves", "absence", "time off", "money", "3 times")),
            "I'm not good at anything. But I don't quit.",
            "Not good at anything in particular, but doesn't lie either. Says right away when something is unknown.",
            List.of("A12_NEW")),
        new HiddenTruth("C12_DESPERATE", TruthKind.NEUTRAL, Set.of("ENDURE"),
            "Asks about pay and benefits twice.",
            List.of(
                p("Can stay a long time", "can't make next month's rent, so applied anywhere", false,
                    "long-term", "long time", "stay long", "6 months", "why here", "why this job", "why did you apply", "motivation", "gap", "4 years",
                    "break"),
                p("Good with customers", "once had a big fight with a customer at the last job (and apologized first)", true,
                    "customer", "complaint", "fight", "argue", "argument", "rude"),
                p("Available weekends", "needs schedule changes on weekends for a family member's hospital visits", true,
                    "weekend", "schedule", "hospital", "available", "availability")),
            "I need money right now. That's all it is.",
            "Applied because money is urgent. Needs time off on weekends for a family member's hospital visits, and once fought with a customer.",
            List.of("A5_GAP")),
        new HiddenTruth("C13_DOUBLE_LIFE", TruthKind.DEFECT, Set.of(),
            "Changes the subject whenever weekends come up.",
            List.of(
                p("Applying full-time", "works 3 days a week at a competitor", true,
                    "side job", "another job", "other job", "somewhere else", "weekend", "full-time", "full time",
                    "currently", "right now"),
                p("Will stay a long time", "applied planning to move if somewhere pays more", true,
                    "long-term", "long time", "stay long", "loyal", "future", "11 months", "7 companies", "change", "job hop", "job-hop", "switch"),
                p("Runs social media", "has photos that look like they were taken inside the company on a personal account", true,
                    "social media", "account", "photo", "marketing", "ads", "advertising")),
            "I have a job right now. If you pay more, I'll switch.",
            "Still works 3 days a week at a competitor, and applied here to compare offers.",
            List.of("A6_JOBHOP")),
        new HiddenTruth("C14_OVERQUALIFIED", TruthKind.GEM, Set.of("LIE_FACE", "TWO_STORIES", "NO_QUESTIONS"),
            "Answers questions before the interviewer gets to ask them.",
            List.of(
                p("Wants to see the front line", "did the same work for 10 years and applied out of boredom", true,
                    "bored", "boring", "10 years", "front line", "why did you apply", "why this job", "motivation", "why here"),
                p("PhD", "has a PhD but only 2 years of hands-on work", false,
                    "phd", "doctorate", "hands-on", "how long"),
                p("27 papers", "cited 4 times, mostly self-citations", true,
                    "paper", "citation", "cited", "impact", "27")),
            "I've already done everything this job involves. That's why I applied.",
            "Has already done all of this work and came out of boredom. Keeps a perfect poker face and answers questions before they are asked.",
            List.of("A11_SENIOR")),
        new HiddenTruth("C15_STUBBORN", TruthKind.GEM, Set.of("HOLD_FOUNDER", "ENDURE", "LIE_FACE"),
            "Cuts the interviewer off to say, \"That won't work.\"",
            List.of(
                p("Can work 6 days a week", "once filed a complaint with the labor office over an unfair dismissal", false,
                    "6 days", "six days", "overtime", "complaint", "labor office", "unfair"),
                p("Admin and taxes", "handled business registration and tax filings alone for 3 years", false,
                    "tax", "taxes", "admin", "business registration", "bookkeeping", "closed", "shut down"),
                p("Flexible", "hands in a resignation when the rules change on a whim", false,
                    "flexible", "rule", "change")),
            "That's against the law. I can't do it that way.",
            "Refuses instructions that break the law or the rules. Handled a business's taxes alone for 3 years and speaks up even to the boss.",
            List.of("A9_FAILED2")),
        minor(true),
        minor(false));

    /**
     * 나이를 속인 미성년자(부풀린 이력의 한 갈래). 첫 주장이 이력서의 나이(19세)다. 손위 형제의 신분증을 도용했으면 id 가 _MINOR_ID 로 끝난다.
     * 여자 지원자는 AgeData.forGender 가 older brother 를 older sister 로 바꾼다.
     */
    private static HiddenTruth minor(boolean stolenId) {
        int claimed = AgeData.minorClaimed(Lang.EN), real = AgeData.MINOR_REAL;
        String way = AgeData.way(stolenId, Gender.MALE, Lang.EN);
        return new HiddenTruth(stolenId ? "C16_MINOR_ID" : "C16_MINOR", TruthKind.DEFECT, Set.of(),
            "Secretly counts on the fingers before giving a birth date.",
            List.of(
                AgeData.ageProbe(claimed, real, stolenId, Gender.MALE, Lang.EN),
                p("1 year at a convenience store", "worked only weekends, for three months", true,
                    "convenience store", "part-time", "1 year", "1 yr", "weekend", "how long"),
                p("Available anytime", "has school on weekdays during the day, so only evenings and weekends", true,
                    "anytime", "weekday", "daytime", "during the day", "schedule", "hours", "available"),
                p("Picks things up fast", "learned the flyer job in a day and handled it alone from the next day", false,
                    "fast", "learn", "pick up", "pick things up", "adapt", "quick")),
            "I'm... seventeen, actually. "
                + (stolenId ? "I showed you a photo of my older brother's ID." : "I changed the birth year when I filled it in."),
            "Actually a " + real + "-year-old high school student who " + way + ". Has school on weekdays during the day.",
            List.of("A18_TEEN"));
    }
}
