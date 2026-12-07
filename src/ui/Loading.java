package ui;

import java.util.ArrayList;
import java.util.List;
import model.Lang;

/**
 * 지원자 서류를 기다리는 화면의 진행 막대. 사람마다 한 줄씩, 내려받기 막대처럼 그린다.
 * 받은 사람은 가득 찬다. 받는 중인 사람은 경과 시간을 한 사람 평균 시간으로 나눠 채우되, 다 받기 전에는 90%에서 멈춘다.
 * 남은 시간도 그 평균으로 어림한 값이다.
 */
public record Loading(List<Item> items, long elapsedMs, long leftMs) {
    public enum State { WAITING, WORKING, DONE }

    /** fill 은 0–1, tookMs 는 받는 데 걸린 시간(받는 중이면 지금까지). */
    public record Item(String code, State state, double fill, long tookMs) {}

    /** 다 받기 전에 한 사람 막대가 올라갈 수 있는 끝. */
    static final double CAP = 0.9;
    static final int BAR_MAX = 30, BAR_MIN = 6;
    /**
     * 막대를 뺀 한 줄의 폭. 한국어: 들여쓰기 2 + "지원자 A  [" 11 + "]  " 3 + "받음  12.3초" 12.
     * 영어: 들여쓰기 2 + "Applicant A  [" 14 + "]  " 3 + "done  12.3s" 11.
     */
    static int lineRest() { return Lang.pick(28, 30); }

    /**
     * 자리마다 시작·끝 시각(아직이면 0)으로 진행 상태를 만든다.
     * guessMs 는 받은 사람이 아직 없을 때 쓰는 한 사람 시간이다.
     */
    public static Loading of(List<String> codes, long[] startMs, long[] endMs, long beganMs, long nowMs, long guessMs) {
        long sum = 0;
        int done = 0;
        for (int i = 0; i < codes.size(); i++) {
            if (endMs[i] > 0) {
                sum += endMs[i] - startMs[i];
                done++;
            }
        }
        double avg = Math.max(1, done > 0 ? (double) sum / done : guessMs);
        var items = new ArrayList<Item>();
        double left = 0;
        for (int i = 0; i < codes.size(); i++) {
            if (endMs[i] > 0) {
                items.add(new Item(codes.get(i), State.DONE, 1, endMs[i] - startMs[i]));
            } else if (startMs[i] > 0) {
                long in = Math.max(0, nowMs - startMs[i]);
                items.add(new Item(codes.get(i), State.WORKING, Math.min(CAP, in / avg), in));
                left += Math.max(0, avg - in);
            } else {
                items.add(new Item(codes.get(i), State.WAITING, 0, 0));
                left += avg;
            }
        }
        long leftMs = done == codes.size() ? 0 : Math.max(1000, Math.round(left));
        return new Loading(List.copyOf(items), Math.max(0, nowMs - beganMs), leftMs);
    }

    public boolean finished() { return items.stream().allMatch(i -> i.state() == State.DONE); }

    public long received() { return items.stream().filter(i -> i.state() == State.DONE).count(); }

    /** 틀 안쪽 폭에 맞춘 막대 폭. 사람 줄이 접히지 않게 줄인다. */
    public static int barWidth(int inner) {
        return Math.max(BAR_MIN, Math.min(BAR_MAX, inner - lineRest()));
    }

    /** 쪽 화면에 넣을 줄들. */
    public List<String> lines(int barWidth) {
        var out = new ArrayList<String>();
        out.add(finished() ? Lang.t("지원자 서류를 모두 받았습니다", "All applicant files received")
                           : Lang.t("지원자 서류를 받는 중입니다", "Receiving applicant files"));
        out.add("");
        for (Item it : items) out.add(Lang.t("지원자 ", "Applicant ") + it.code() + "  [" + bar(it, barWidth) + "]  " + label(it));
        out.add("");
        long sec = elapsedMs / 1000, left = (leftMs + 999) / 1000;
        if (Lang.en()) {
            var tail = new StringBuilder().append(received()).append('/').append(items.size()).append(" received   ")
                .append(sec).append("s elapsed");
            if (!finished()) tail.append(", about ").append(left).append("s left");
            out.add(tail.toString());
        } else {
            var tail = new StringBuilder().append(received()).append('/').append(items.size()).append("명 받음   경과 ")
                .append(sec).append("초");
            if (!finished()) tail.append(", 약 ").append(left).append("초 남음");
            out.add(tail.toString());
        }
        return out;
    }

    static String bar(Item it, int width) {
        int n = (int) Math.floor(it.fill() * width);
        var b = new StringBuilder(width);
        for (int i = 0; i < width; i++) {
            if (i < n) b.append('=');
            else if (i == n && it.state() == State.WORKING) b.append('>');
            else b.append(' ');
        }
        return b.toString();
    }

    private static String label(Item it) {
        return switch (it.state()) {
            case DONE -> it.tookMs() > 0
                ? String.format(java.util.Locale.ROOT, Lang.t("받음  %.1f초", "done  %.1fs"), it.tookMs() / 1000.0)
                : Lang.t("받음", "done");
            case WORKING -> Lang.t("받는 중", "working");
            case WAITING -> Lang.t("대기 중", "waiting");
        };
    }
}
