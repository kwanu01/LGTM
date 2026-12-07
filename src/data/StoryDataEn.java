package data;

import java.util.List;

/**
 * 90일 이야기의 우연 사건과 시점 표시의 영어판. 사건의 개수와 순서는 한국어판과 같다.
 * 일상 배경의 시점은 Week 1–Month 3, 기밀 배경은 한국어판과 같은 D+ 표시를 쓴다.
 */
final class StoryDataEn {
    private StoryDataEn() {}

    static final List<String> MUNDANE_EVENTS = List.of(
        "a new team lead took over", "a competitor opened right next door", "a big client ended its contract",
        "heavy snow blocked the commute for three days", "a customer or coworker posted something praising them",
        "the computer system was down for a day", "a big unplanned event got booked", "a coworker suddenly quit",
        "head office showed up for an unannounced inspection", "the workplace moved to another building",
        "got put in charge of training new hires", "the flu went around and half the staff called in sick",
        "the boss gave an interview to the local paper", "a competitor tried to poach them",
        "complaints all piled up in one week", "the budget was cut in half",
        "at a team dinner, the boss promised an on-the-spot bonus",
        "a piece of equipment broke and took two weeks to fix");

    static final List<String> SECRET_EVENTS = List.of(
        "a power outage left a 4-hour gap in the records", "an outside auditor arrived unannounced",
        "there was one more person than the access log showed",
        "a sealed window stayed open all night", "the containment room ran 2 degrees cold for two days",
        "the higher-ups changed the report form",
        "three staff members said they had the same dream",
        "the observation equipment recorded the same number for a whole day",
        "the predecessor's locker was locked again",
        "security clearances were re-reviewed", "the night shift was cut to half its staff",
        "a name was added to the retrieval list",
        "every clock in the hallway was 7 minutes slow", "another agency sent an official request for cooperation",
        "the elevator stopped at basement level 3",
        "identity checks went up to two steps");

    static final List<String> HIRE_LABELS = List.of("Week 1", "Week 2", "Week 4", "Week 6", "Month 2", "Month 3");
    static final List<String> ELSEWHERE_LABELS = List.of("Month 1", "Month 2", "Month 3");
}
