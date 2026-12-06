package io;

import core.Selection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** 라운드 결과를 career.log 에 한 줄씩 덧붙인다. 쓰기에 실패해도 게임은 계속한다. */
public final class CareerLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final Path file;

    public CareerLog(Path file) { this.file = file; }

    /** 지난 게임의 첫 배경 id(career.log 의 마지막 R01 줄). 기록이 없으면 empty. */
    public Optional<String> lastFirstScenario() {
        if (file == null || !Files.isRegularFile(file)) return Optional.empty();
        try {
            var lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0; i--) {
                var parts = lines.get(i).trim().split("\\s+");
                if (parts.length > 3 && parts[2].equals("R01")) return Optional.of(parts[3]);
            }
        } catch (IOException | RuntimeException ignored) {
            // 읽지 못하면 피할 배경 없이 시작한다.
        }
        return Optional.empty();
    }

    public void append(Selection s) {
        if (file == null) return;
        var who = s.hired().who();
        String line = String.format("%s  R%02d  %-12s  %s %s%s  %s  %.0f점%n", LocalDateTime.now().format(TIME),
            s.round().number(), s.scenario().id(), who.code(), who.name(), s.refused() ? "(거절)" : "",
            s.grade(), s.score());
        try {
            Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // 기록 실패로 게임을 멈추지 않는다.
        }
    }
}
