package ui;

import ai.AttitudeState;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import model.Gender;
import model.Interviewee;

/**
 * 지원자 얼굴. 성격마다 얼굴 윤곽과 평소 표정이 다르다(허세형은 머리가 높고 턱이 넓고, 논리폭격형은 네모, 붙임성형은 큰 귀의
 * 동그라미, 공격형은 역삼각형, 주도형은 방패꼴 ...). 머리 모양은 성별·나이에 맞는 16종 가운데 사람마다 하나가 정해지고, 한 면접의 세 사람은 겹치지 않는다.
 * 50세부터는 머리카락이 희다. 기괴 변주는 소품(갓, 고글, 안테나 ...)으로 보인다. 역할(부풀린 이력·숨은 적임자·무난한 지원자)은 그림에 드러내지 않는다.
 * 태도 5종은 눈썹·눈·입·땀으로, 프레임 1(대답을 고르는 중)은 눈동자를 옆으로 돌리거나 눈을 깜빡여 그린다.
 * 폭 17칸, 큰 화면 9줄 / 좁은 화면 5줄. ASCII만 쓰고 역슬래시는 쓰지 않는다(한글 Windows 콘솔에서 원화 기호로 보인다).
 */
public final class Portrait {
    private Portrait() {}

    public static final int WIDTH = 17, ROWS = 9;
    /** 좁은 화면에 남기는 줄: 머리, 눈썹, 눈, 입, 턱. */
    private static final int[] SMALL = {1, 2, 3, 5, 6};
    private static final int CROWN = 0, HAIR = 1, BROW = 2, EYE = 3, NOSE = 4, MOUTH = 5;

    public enum Hair { PART, POMPADOUR, BOB, LONG, WAVY, PONY, BUN, PERM, BUZZ, MOHAWK, BANGS, SPIKY, RECEDING, GRAY_SLICK, BALD, SIDES }

    enum Eyes { PLAIN, SMUG, CLOSED, ROUND, SQUARE, WALL, GLARE, BIG, MONOCLE, BRIGHT, SLEEPY }

    /** 눈썹 한 쌍. 넓은 얼굴은 4칸, 좁은 얼굴은 3칸짜리를 쓴다. */
    enum Brow {
        ARCH(".--.", ".--.", ".-.", ".-."),
        SMUG(".--.", ",-^.", ".-.", ",^."),
        LOGIC(".--.", ".-^.", ".-.", ".^."),
        FLAT("----", "----", "---", "---"),
        ODD("----", ".--.", "---", ".-."),
        WORRY("_.-'", "`-._", ".-'", "`-."),
        ANGRY("`-._", "_.-'", "`-.", ".-'"),
        LOW("____", "____", "___", "___"),
        BOLD("====", "====", "===", "===");

        final String left4, right4, left3, right3;

        Brow(String left4, String right4, String left3, String right3) {
            this.left4 = left4;
            this.right4 = right4;
            this.left3 = left3;
            this.right3 = right3;
        }
    }

    /**
     * 성격 하나의 얼굴. rows 의 '^'는 정수리 선(머리 모양이 글자를 정한다), '#'은 머리카락 자리다.
     * left·right 는 두 눈의 가운데 열. mouth 의 GRIN 은 입 칸을 꽉 채운 웃음이다.
     */
    record Shape(String[] rows, int left, int right, Eyes eyes, Brow brow, String mouth, Hair... likes) {}

    private static final Map<String, Shape> SHAPES = Map.ofEntries(
        Map.entry("B1_BLOW", new Shape(new String[] {          // 높은 정수리, 넓은 턱
            "   ,-^^^^^^^-.",
            "  (###########)",
            "   |         |",
            "  (|         |)",
            "   |         |",
            "  .'         `.",
            "  |___________|",
            "  .-'|  v  |`-.",
            " |;i :  $  : i;|"}, 6, 10, Eyes.SMUG, Brow.SMUG, ".___/",
            Hair.POMPADOUR, Hair.WAVY, Hair.GRAY_SLICK)),
        Map.entry("B2_MUTE", new Shape(new String[] {          // 좁고 긴 벽돌
            "    .^^^^^^^.",
            "    |#######|",
            "    |       |",
            "   (|       |)",
            "    |       |",
            "    |       |",
            "    |_______|",
            "  .--|=====|--.",
            " |;i |     | i;|"}, 6, 10, Eyes.PLAIN, Brow.FLAT, "---",
            Hair.BANGS, Hair.BUZZ, Hair.LONG)),
        Map.entry("B5_LOGIC", new Shape(new String[] {         // 네모
            " .^^^^^^^^^^^^^.",
            " |#############|",
            " |             |",
            " |             |",
            " |             |",
            " |             |",
            " |_____________|",
            "  .--'|`v'|`--.",
            " |;i  : # :  i;|"}, 5, 11, Eyes.SQUARE, Brow.LOGIC, "-----",
            Hair.PART, Hair.RECEDING, Hair.BOB, Hair.BALD)),
        Map.entry("B6_OBLIV", new Shape(new String[] {         // 울퉁불퉁한 감자
            "   _.^^^^^^-._",
            " .'###########`.",
            " |             )",
            "(|              )",
            " (             |",
            "  `.          .'",
            "    `-.____.-'",
            "  .-'|`---'|`-.",
            " |;i :  ||  : i;|"}, 5, 11, Eyes.WALL, Brow.ARCH, "._.",
            Hair.MOHAWK, Hair.PERM, Hair.SPIKY)),
        Map.entry("B8_HOSTILE", new Shape(new String[] {       // 역삼각형, 뾰족한 턱
            " ._,^^^^^^^^^,_.",
            " |#############|",
            " |             |",
            " |             |",
            "  |           |",
            "   |         |",
            "    `.     .'",
            "  .--'`.V.'`--.",
            " |::|   |   |::|"}, 5, 11, Eyes.GLARE, Brow.ANGRY, "---",
            Hair.SPIKY, Hair.BUZZ, Hair.MOHAWK)),
        Map.entry("B9_SENTI", new Shape(new String[] {         // 눈물방울, 큰 눈, 목도리
            "     _.-^-._",
            "   .'#######`.",
            "  (           )",
            " (             )",
            " (             )",
            "  `.         .'",
            "    `-.___.-'",
            "  .-~~~~~~~~~-.",
            " |;i  ~~~~~  i;|"}, 5, 11, Eyes.BIG, Brow.WORRY, "._.",
            Hair.LONG, Hair.WAVY, Hair.BOB)),
        Map.entry("B10_CORP", new Shape(new String[] {         // 반듯한 증명사진 얼굴, 넥타이
            "   _.-^^^^^-._",
            " .'###########`.",
            " |             |",
            "(|             |)",
            " |             |",
            " `.           .'",
            "   `-._____.-'",
            " .--'|`-v-'|`--.",
            "|;i  :  #  :  i;|"}, 5, 11, Eyes.PLAIN, Brow.ARCH, "`---'",
            Hair.PART, Hair.GRAY_SLICK, Hair.BUN, Hair.RECEDING)),
        Map.entry("B11_FAST", new Shape(new String[] {         // 총알처럼 솟은 정수리
            "      .^^^.",
            "    .'#####`.",
            "   .'       `.",
            "  (|         |)",
            "   |         |",
            "   |         |",
            "   `-._____.-'",
            "  .-'|  |  |`-.",
            " |;i :  |  : i;|"}, 6, 10, Eyes.PLAIN, Brow.ARCH, ".o.",
            Hair.SPIKY, Hair.BUZZ, Hair.PONY)),
        Map.entry("B12_OBS", new Shape(new String[] {          // 갸름한 달걀, 한쪽 외알 안경
            "     _.^^^._",
            "   .'#######`.",
            "   |         |",
            "  (|         |)",
            "   |         |",
            "   |         |",
            "    `.     .'",
            "   .-'`._.'`-.",
            "  |;i  : :  i;|"}, 6, 10, Eyes.MONOCLE, Brow.ODD, "-",
            Hair.BALD, Hair.BUN, Hair.PART)),
        Map.entry("B13_FRIENDLY", new Shape(new String[] {     // 둥근 얼굴에 큰 귀, 웃는 눈, 후드티
            "   _.-^^^^^-._",
            "  .'#########`.",
            " (             )",
            "(|             |)",
            " (             )",
            "  `.         .'",
            "   `-._____.-'",
            "  .-'(_____)`-.",
            "|;i   o   o   i;|"}, 5, 11, Eyes.CLOSED, Brow.ARCH, "GRIN",
            Hair.PONY, Hair.PERM, Hair.BUZZ)),
        Map.entry("B14_EAGER", new Shape(new String[] {        // 이마가 넓은 전구, 쥔 두 주먹, 지퍼 올린 운동복
            "    _.-^^^-._",
            "  .'#########`.",
            " (             )",
            "(|             |)",
            "  (           )",
            "   `.       .'",
            "     `-._.-'",
            "  .-'| |=| |`-.",
            "(o);i :|=|: i;(o)"}, 5, 11, Eyes.BRIGHT, Brow.ARCH, "`._.'",
            Hair.POMPADOUR, Hair.PONY, Hair.SPIKY)),
        Map.entry("B15_EASY", new Shape(new String[] {         // 정수리가 납작하고 볼이 넉넉한 얼굴, 반쯤 감은 눈, 가디건
            "  .-^^^^^^^^^-.",
            " .'###########`.",
            " |             |",
            "(|             |)",
            "(               )",
            "(               )",
            " `-._________.-'",
            " .-'|  : :  |`-.",
            "|;i |  : :  | i;|"}, 5, 11, Eyes.SLEEPY, Brow.FLAT, "`-'",
            Hair.WAVY, Hair.LONG, Hair.SIDES)),
        Map.entry("B16_LEAD", new Shape(new String[] {         // 방패꼴, 각진 턱, 굵은 눈썹, 깃을 연 정장
            " .-^^^^^^^^^^^-.",
            " |#############|",
            " |             |",
            "(|             |)",
            " |             |",
            "  `.         .'",
            "    |_______|",
            " _.-'`.   .'`-._",
            "|;i    `.'    i;|"}, 5, 11, Eyes.PLAIN, Brow.BOLD, ".___.",
            Hair.PART, Hair.GRAY_SLICK, Hair.BUN, Hair.BOB)));

    private static final Shape FALLBACK = SHAPES.get("B10_CORP");

    /** 한 사람의 얼굴 설정. quirk 는 기괴 변주 id(없으면 null), nose 는 사람마다 정해지는 코 모양. */
    public record Look(Shape shape, Hair hair, boolean gray, String quirk, char nose) {}

    /** 성격·머리 모양·흰머리·기괴 변주를 직접 고른 얼굴. 검사와 미리보기에 쓴다. */
    public static Look of(String traitId, Hair hair, boolean gray, String quirk) {
        return new Look(SHAPES.getOrDefault(traitId, FALLBACK), hair, gray, quirk, 'L');
    }

    /** 면접 index 번째 지원자의 얼굴. 앞사람들이 쓴 머리 모양은 고르지 않는다. 같은 사람은 언제 불러도 같은 얼굴이다. */
    public static Look look(List<Interviewee> people, int index) {
        var used = EnumSet.noneOf(Hair.class);
        Look out = null;
        for (int i = 0; i <= index && i < people.size(); i++) {
            out = look(people.get(i), used);
            used.add(out.hair());
        }
        return out;
    }

    static Look look(Interviewee who, Set<Hair> taken) {
        var r = new Random(who.name().hashCode() * 31L + who.age());
        Shape shape = SHAPES.getOrDefault(who.trait().id(), FALLBACK);
        var likes = Set.of(shape.likes());
        var options = new ArrayList<Hair>();
        for (Hair h : Hair.values())
            if (fits(h, who.gender(), who.age()) && !taken.contains(h))
                for (int k = likes.contains(h) ? 4 : 1; k > 0; k--) options.add(h);
        Hair hair = options.isEmpty() ? Hair.PART : options.get(r.nextInt(options.size()));
        char nose = "LLJ,".charAt(r.nextInt(4));
        String quirk = who.quirkOrNull() == null ? null : who.quirkOrNull().id();
        return new Look(shape, hair, who.age() >= 50, quirk, nose);
    }

    /** 성별·나이에 어울리는 머리 모양인가. */
    public static boolean fits(Hair h, Gender gender, int age) {
        boolean man = gender == Gender.MALE;
        return switch (h) {
            case PART -> true;
            case POMPADOUR -> man;
            case BOB, LONG, WAVY, PONY, BUN -> !man;
            case PERM -> !man || age <= 40;
            case BUZZ -> man || age <= 35;
            case MOHAWK -> man && age <= 35;
            case BANGS -> age <= 35;
            case SPIKY -> age <= 40;
            case RECEDING, BALD -> man && age >= 35;
            case SIDES -> man && age >= 45;
            case GRAY_SLICK -> age >= 50;
        };
    }

    static int height(boolean small) { return small ? SMALL.length : ROWS; }

    public static List<String> draw(Look look, AttitudeState state, int frame, boolean small) {
        Shape s = look.shape();
        char[][] g = new char[ROWS][WIDTH];
        for (int y = 0; y < ROWS; y++) {
            String row = y < s.rows().length ? s.rows()[y] : "";
            for (int x = 0; x < WIDTH; x++) g[y][x] = x < row.length() ? row.charAt(x) : ' ';
        }
        boolean gat = "D2_PAST".equals(look.quirk());
        hair(g, s, look.hair(), look.gray());
        face(g, s, look, state, frame % 2 == 1);
        if (look.hair() == Hair.BANGS) bangs(g, s);
        if (look.quirk() != null) quirk(g, s, look.quirk());
        if (gat) gat(g, s);

        var rows = new ArrayList<String>();
        if (small) for (int y : SMALL) rows.add(new String(g[y]));
        else for (char[] row : g) rows.add(new String(row));
        return rows;
    }

    // ---- 머리 ----

    private static void hair(char[][] g, Shape s, Hair h, boolean gray) {
        for (int x = 0; x < WIDTH; x++) {
            if (g[CROWN][x] == '^') g[CROWN][x] = switch (h) {
                case POMPADOUR, WAVY -> '~';
                case PERM -> 'o';
                case BUZZ, MOHAWK -> '.';
                case SPIKY -> '^';
                case GRAY_SLICK -> '=';
                default -> '-';
            };
            if (g[HAIR][x] == '#') {
                char c = switch (h) {
                    case LONG -> '|';
                    case PERM -> x % 2 == 0 ? 'o' : 'O';
                    case BUZZ, MOHAWK -> '.';
                    case GRAY_SLICK -> ':';
                    case BALD, SIDES -> ' ';
                    case RECEDING -> x <= 8 ? '/' : ' ';
                    default -> '/';
                };
                g[HAIR][x] = gray && (c == '/' || c == '|') ? ':' : c;
            }
        }
        switch (h) {
            case BALD -> {
                int x = first(s.rows()[HAIR], '#');
                if (x >= 0) { g[HAIR][x + 1] = ','; g[HAIR][x + 2] = '\''; }
            }
            case MOHAWK -> { for (int x = 7; x <= 9; x++) { g[CROWN][x] = '|'; g[HAIR][x] = '|'; } }
            case BUN -> put(g, CROWN, 7, "(@)");
            case PONY -> {
                int r = last(g[CROWN]);
                if (r + 2 < WIDTH) put(g, CROWN, r + 1, ",@");
                else if (last(g[HAIR]) + 1 < WIDTH) g[HAIR][last(g[HAIR]) + 1] = '@';
            }
            case PERM -> sides(g, s, CROWN, BROW, 'o', 'o');
            case SIDES -> sides(g, s, HAIR, BROW, ':', ':');
            case BOB -> sides(g, s, BROW, MOUTH, '/', '/');
            case LONG -> sides(g, s, BROW, 6, gray ? ':' : '|', gray ? ':' : '|');
            case WAVY -> sides(g, s, BROW, 6, '{', '}');
            default -> { }
        }
    }

    /** 얼굴 바깥 칸(귀가 있으면 귀 자리)에 머리카락을 늘어뜨린다. */
    private static void sides(char[][] g, Shape s, int from, int to, char left, char right) {
        for (int y = from; y <= to; y++) {
            String row = s.rows()[y];
            int l = firstSolid(row), r = lastSolid(row);
            if (l < 0) continue;
            boolean ears = l + 1 < row.length() && row.charAt(l) == '(' && row.charAt(l + 1) == '|';
            int lx = ears ? l : l - 1, rx = ears ? r : r + 1;
            if (lx >= 0 && (ears || g[y][lx] == ' ')) g[y][lx] = left;
            if (rx < WIDTH && (ears || g[y][rx] == ' ')) g[y][rx] = right;
        }
    }

    /** 앞머리가 눈썹과 왼쪽 눈을 덮는다. 오른쪽 눈만 보인다. */
    private static void bangs(char[][] g, Shape s) {
        int[] run = run(s.rows()[BROW], 8);
        for (int x = run[0]; x <= run[1]; x++) g[BROW][x] = '/';
        int[] eyes = run(s.rows()[EYE], 8);
        for (int x = eyes[0]; x <= Math.min(8, eyes[1]); x++) g[EYE][x] = '/';
    }

    // ---- 얼굴 ----

    private static void face(char[][] g, Shape s, Look look, AttitudeState state, boolean aside) {
        boolean calm = state == AttitudeState.CALM;
        Brow brow = switch (state) {
            case CALM -> s.brow();
            case NERVOUS, PANIC -> Brow.WORRY;
            case ANGRY -> Brow.ANGRY;
            case BROKEN -> Brow.LOW;
        };
        // 4칸 눈썹은 바깥에 빈칸이 하나 더 남을 때만 쓴다. 테두리에 붙으면 선처럼 보인다.
        boolean wide = blank(s.rows()[BROW], s.left() - 3, s.left() + 1) && blank(s.rows()[BROW], s.right() - 1, s.right() + 3);
        if (wide) {
            put(g, BROW, s.left() - 2, brow.left4);
            put(g, BROW, s.right() - 1, brow.right4);
        } else {
            put(g, BROW, s.left() - 1, brow.left3);
            put(g, BROW, s.right() - 1, brow.right3);
        }

        Eyes style = eyesFor(s.eyes(), state, look.quirk());
        char p = switch (state) {
            case PANIC -> 'O';
            case BROKEN -> '.';
            default -> 'o';
        };
        if ("D8_FUTURE".equals(look.quirk())) {             // 고글 끈은 눈보다 먼저 깔아 렌즈 안을 채우지 않는다
            int[] run = run(s.rows()[EYE], 8);
            for (int x = run[0]; x <= run[1]; x++) if (g[EYE][x] == ' ') g[EYE][x] = '=';
        }
        center(g, EYE, s.left(), eye(style, p, aside, true, calm));
        center(g, EYE, s.right(), eye(style, p, aside, false, calm));
        if (style == Eyes.ROUND || style == Eyes.SQUARE) g[EYE][8] = '-';

        g[NOSE][8] = look.nose();
        if (style == Eyes.CLOSED && calm) {
            put(g, NOSE, s.left() - 1, "//");
            put(g, NOSE, s.right(), "//");
        }
        if (s.eyes() == Eyes.BIG && state != AttitudeState.ANGRY) {
            g[NOSE][s.right()] = ',';
            if (!calm) g[NOSE][s.left()] = ',';
        }

        int[] room = run(s.rows()[MOUTH], 8);
        int width = room[1] - room[0] + 1;
        String mouth = switch (state) {
            case CALM -> s.mouth().equals("GRIN") ? "[" + "T".repeat(width - 2) + "]" : s.mouth();
            case NERVOUS -> ".~~~.";
            case PANIC -> "(O)";
            case ANGRY -> width >= 7 ? "[vVVVv]" : "[vVv]";
            case BROKEN -> ".-.";
        };
        center(g, MOUTH, 8, mouth);

        if (state == AttitudeState.NERVOUS || state == AttitudeState.PANIC) sweat(g, true);
        if (state == AttitudeState.PANIC) sweat(g, false);
    }

    /** 태도에 따라 눈 모양을 바꾼다. 안경·외알 안경·큰 눈은 그대로 두고 눈동자만 바뀐다. */
    private static Eyes eyesFor(Eyes base, AttitudeState state, String quirk) {
        if ("D8_FUTURE".equals(quirk)) return base == Eyes.SQUARE ? Eyes.SQUARE : Eyes.ROUND;
        return switch (state) {
            case CALM -> base;
            case ANGRY -> switch (base) {
                case PLAIN, SMUG, CLOSED, WALL, GLARE, BRIGHT, SLEEPY -> Eyes.GLARE;
                default -> base;
            };
            default -> switch (base) {
                case SMUG, CLOSED, GLARE, BRIGHT, SLEEPY -> Eyes.PLAIN;
                default -> base;
            };
        };
    }

    private static String eye(Eyes style, char p, boolean aside, boolean left, boolean calm) {
        return switch (style) {
            case PLAIN -> p == 'O' ? "(O)" : aside ? p + "--" : "-" + p + "-";
            case SMUG -> aside ? p + "--" : "-" + (left || !calm ? p : 'O') + "-";
            case CLOSED -> aside ? ".-." : ".^.";
            case ROUND, BIG -> aside ? "(-)" : "(" + p + ")";
            case SQUARE -> aside ? "[" + p + "  ]" : "[ " + p + " ]";
            case WALL -> (left != aside) ? p + "--" : "--" + p;
            case GLARE -> aside ? p + "--" : left ? "=" + p + "-" : "-" + p + "=";
            case MONOCLE -> left ? (aside ? p + "--" : "-" + p + "-") : (aside ? "(-)" : "(" + p + ")");
            case BRIGHT -> aside ? "O--" : "-O-";
            case SLEEPY -> aside ? "o_-" : "-_-";
        };
    }

    /** 땀방울: 눈썹 줄의 얼굴 바깥. */
    private static void sweat(char[][] g, boolean right) {
        char[] row = g[BROW];
        if (right) {
            int r = last(row);
            if (r + 1 < WIDTH) row[r + 1] = ',';
        } else {
            int l = firstSolid(new String(row));
            if (l > 0) row[l - 1] = ',';
        }
    }

    // ---- 기괴 변주 소품 ----

    private static void quirk(char[][] g, Shape s, String id) {
        switch (id) {
            case "D1_IS_AI" -> {                      // 귀 자리의 나사와 정수리 안테나
                ears(g, s, '#');
                if (g[CROWN][8] != ' ') g[CROWN][8] = '!';
            }
            case "D3_OBJECT" -> put(g, 8, WIDTH - 3, "[?]");   // 손에 든 정체불명의 병
            case "D4_KNOWS" -> put(g, 8, 7, "[3]");            // 가슴에 3층 출입증
            case "D5_COUNTS" -> {                     // 머리 둘레에 세던 숫자
                int[][] spots = {{CROWN, 0}, {CROWN, WIDTH - 1}, {BROW, 0}, {BROW, WIDTH - 1}, {HAIR, 0}, {HAIR, WIDTH - 1}};
                char n = '1';
                for (int[] at : spots) if (n <= '3' && g[at[0]][at[1]] == ' ') g[at[0]][at[1]] = n++;
            }
            case "D6_SINGS" -> {                      // 올림표와 내림표
                if (g[CROWN][1] == ' ') g[CROWN][1] = '#';
                if (g[CROWN][WIDTH - 2] == ' ') g[CROWN][WIDTH - 2] = 'b';
            }
            case "D7_NONAME" -> put(g, 8, 6, "[??]");          // 이름표에 물음표
            case "D8_FUTURE" -> ears(g, s, '=');               // 고글 끈
            default -> { }
        }
    }

    /** 갓: 정수리와 머리카락 줄을 갓으로 덮고, 갓끈을 양옆에 늘어뜨린다. */
    private static void gat(char[][] g, Shape s) {
        java.util.Arrays.fill(g[CROWN], ' ');
        put(g, CROWN, 6, ".---.");
        java.util.Arrays.fill(g[HAIR], '_');
        put(g, HAIR, 6, "|___|");
        for (int y = BROW; y <= MOUTH; y++) {
            String row = s.rows()[y];
            int l = firstSolid(row), r = lastSolid(row);
            boolean ears = row.charAt(l) == '(' && row.charAt(l + 1) == '|';
            int lx = ears ? l - 1 : l - 1, rx = ears ? r + 1 : r + 1;
            if (lx >= 0) g[y][lx] = ':';
            if (rx < WIDTH) g[y][rx] = ':';
        }
    }

    private static void ears(char[][] g, Shape s, char c) {
        String row = s.rows()[EYE];
        int l = firstSolid(row), r = lastSolid(row);
        if (row.charAt(l) == '(' && row.charAt(l + 1) == '|') { g[EYE][l] = c; g[EYE][r] = c; }
        else {
            if (l > 0) g[EYE][l - 1] = c;
            if (r + 1 < WIDTH) g[EYE][r + 1] = c;
        }
    }

    // ---- 칸 계산 ----

    private static void put(char[][] g, int y, int x, String s) {
        for (int i = 0; i < s.length(); i++) if (x + i >= 0 && x + i < WIDTH) g[y][x + i] = s.charAt(i);
    }

    private static void center(char[][] g, int y, int c, String s) { put(g, y, c - s.length() / 2, s); }

    /** row 에서 col 을 포함하는 빈칸 구간 [시작, 끝]. */
    private static int[] run(String row, int col) {
        int a = col, b = col;
        while (a - 1 >= 0 && at(row, a - 1) == ' ') a--;
        while (b + 1 < WIDTH && at(row, b + 1) == ' ') b++;
        return new int[] {a, b};
    }

    private static boolean blank(String row, int from, int to) {
        for (int x = from; x <= to; x++) if (x < 0 || at(row, x) != ' ') return false;
        return true;
    }

    private static char at(String row, int x) { return x < row.length() ? row.charAt(x) : ' '; }

    private static int first(String row, char c) { return row.indexOf(c); }

    private static int firstSolid(String row) {
        for (int x = 0; x < row.length(); x++) if (row.charAt(x) != ' ') return x;
        return -1;
    }

    private static int lastSolid(String row) {
        for (int x = row.length() - 1; x >= 0; x--) if (row.charAt(x) != ' ') return x;
        return -1;
    }

    private static int last(char[] row) {
        for (int x = row.length - 1; x >= 0; x--) if (row[x] != ' ') return x;
        return -1;
    }
}
