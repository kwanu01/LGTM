package data;

import java.util.List;
import java.util.Map;
import model.Incident;
import model.Role;

/**
 * 일터 사건의 영어판. 배경·역할·순서·법 문제 여부는 한국어판과 같다.
 * 나라를 정하지 않으므로 법 이름·기관 이름·처분 기간·금액은 쓰지 않는다. 한국 기관(언론중재위원회, 세무서의 가산세 등)은 일반적인 말로 옮겼다.
 * text 는 90일 이야기 줄거리에 들어가므로 주어(the hire)를 밝힌다. label 은 면접 복기와 한 줄 평 사실에 쓰는 짧은 이름이다.
 */
final class IncidentDataEn {
    private IncidentDataEn() {}

    private static Incident bad(String text, String label) { return new Incident(Role.TRAP, text, label, true); }
    private static Incident good(String text) { return new Incident(Role.GEM, text, "", false); }
    private static Incident slip(String text) { return new Incident(Role.BASE, text, "", false); }

    static final Map<String, List<Incident>> BY_SCENARIO = Map.ofEntries(
        Map.entry("CVS_NIGHT", List.of(
            bad("Before dawn, the hire sells cigarettes to a teenager lying about their age without properly checking the ID. "
                + "An inspection catches it, and the store is ordered to close temporarily.",
                "Store closed for selling cigarettes to a minor"),
            good("Before dawn, a high school student hands over an older brother's ID. The hire compares the photo with the face, "
                + "refuses to sell the cigarettes and sends the student away. The store owner writes it in the shift log."),
            slip("Taking a parcel drop-off before dawn, the hire gets one digit of the tracking number wrong, and the customer "
                + "comes back the next day."))),
        Map.entry("CHICKEN", List.of(
            bad("The hire serves beer to high school students who took off their uniforms, without checking IDs. Someone reports "
                + "it, and the restaurant is ordered to close temporarily.",
                "Restaurant closed for serving alcohol to minors"),
            good("The hire notices that the ID one customer in a big group hands over has someone else's photo, and serves that "
                + "table soft drinks instead of alcohol."),
            slip("On an evening when delivery and dine-in orders pile up at once, the hire brings out one table's food 30 "
                + "minutes late."))),
        Map.entry("GAME_QA", List.of(
            bad("The hire breaks the security pledge and posts unreleased game screens on personal social media. It turns into a "
                + "leak, and the company asks the police to investigate.",
                "Pre-release leak, police investigation"),
            good("The hire writes up a bug others walked right past, a payment screen that charges twice, down to the exact "
                + "steps to reproduce it, and it gets stopped before launch."),
            slip("The hire loses a test device's charger, and one model can't be tested for half a day."))),
        Map.entry("STARTUP_BE", List.of(
            bad("The hire downloads customer data from the production server to a personal laptop, and the file leaks out. The "
                + "company has to report a data breach and gets investigated.",
                "Customer data breach, company investigated"),
            good("The hire gets an outage alert before dawn, finds the cause alone and has the service back up in 30 minutes."),
            slip("The hire skips one test before a deploy, and the next morning a small display bug comes in as a customer "
                + "inquiry."))),
        Map.entry("DESIGN_STUDIO", List.of(
            bad("The hire makes a client's poster with a paid font that was never licensed. The font company sends a formal "
                + "demand letter, and the studio pays a settlement.",
                "Font copyright violation, settlement paid"),
            good("The hire realizes the reference image a client sent copies someone else's work and redraws the draft from "
                + "scratch, heading off a dispute."),
            slip("The hire sends the print shop a file with the wrong color settings, and the posters come out muddy."))),
        Map.entry("SOLO_FIRST", List.of(
            bad("The hire misses the deadline for issuing tax invoices and doesn't tell the founder, and the tax office hits the "
                + "company with a late penalty.",
                "Late tax invoices, penalty from the tax office"),
            good("The hire finds that a contract the founder overlooked leaves out the payment date, and gets it fixed before "
                + "signing."),
            slip("The hire attaches another client's quote to an email to a client by mistake, then sends an apology right "
                + "away."))),
        Map.entry("CRISIS_PR", List.of(
            bad("The hire puts unverified accident figures in a press release and sends it out, and the company receives a "
                + "formal demand to publish a correction.",
                "Press release error, correction demanded"),
            good("The hire notices the photo of the accident scene was taken on a different day and stops the press release "
                + "just before it goes out."),
            slip("The hire takes a reporter's call, misses connecting it to the right person, and calls back an hour later."))),
        Map.entry("FACTORY", List.of(
            bad("The hire lets the crew skip the forklift zone controls, a worker gets hurt, and labor officials put the center "
                + "through a safety inspection.",
                "Worker injured, safety inspection"),
            good("Before dawn, the hire finds the stock count is 37 off from the books and prevents wrong shipments the next "
                + "day."),
            slip("The hire leaves one inbound shipment out of the handover note, and the morning shift starts 30 minutes "
                + "late."))),
        Map.entry("OBSERVE_3", List.of(
            bad("The hire changes the times in the observation log after the fact. An audit flags it as falsified records, and "
                + "the observation room is put under internal investigation.",
                "Falsified log, internal investigation"),
            good("The hire finds a 3-second signal in the original records that another log keeper missed, and reports it."),
            slip("The hire forgets to sign the shift log and gets asked to confirm it the next day."))),
        Map.entry("ERASE_TEAM", List.of(
            bad("The hire photographs the erasure target list with a personal phone, gets caught in a security check, and the "
                + "whole team is put under internal investigation.",
                "Target list photographed, internal investigation"),
            good("Just before an erasure, the hire spots a small discrepancy in the paperwork, realizes the target is the wrong "
                + "person, and stops the operation."),
            slip("The hire forgets the erasure device's batteries, and the team heads out 20 minutes late."))),
        Map.entry("CONTAIN", List.of(
            bad("The hire skips the containment lock check and just signs off. The entity gets out into the hallway, and the unit "
                + "is put under internal investigation.",
                "Skipped lock check, internal investigation"),
            good("The hire sees the containment room temperature rise 0.4 degrees, reports it before anyone else, and prevents a "
                + "breach."),
            slip("At shift handover, the hire passes on the wrong feeding time, and the next shift has to check it again."))),
        Map.entry("FRONT_CO", List.of(
            bad("The hire accidentally posts a photo of the agency's interior in an ad for the front company. It gets taken down, "
                + "but the agency opens a leak investigation.",
                "Interior photo exposed, leak investigation"),
            good("The hire sees through an outside reporter posing as an investor and cuts the conversation off before the cover "
                + "is blown."),
            slip("The hire copies one number wrong in the ad spending report and has to write it again."))),
        Map.entry("DATA_PURGE", List.of(
            bad("The hire keeps a copy of records that were supposed to be deleted. A security audit catches it, and the whole "
                + "unit is put under internal investigation.",
                "Copy of deleted records, internal investigation"),
            good("The hire finds 12 records of unrelated citizens mixed into the deletion list and puts them back instead of "
                + "deleting them."),
            slip("The hire forgets to save the cleansing job log and has to rerun one batch."))));
}
