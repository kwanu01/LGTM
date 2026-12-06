package core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** LLM 지연·파싱 실패·상태 불일치를 남기는 진단 로그. 경로가 없으면 아무것도 하지 않는다. */
public final class GameLog {
    private static volatile Path file;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss");

    private GameLog() {}

    public static void open(Path path) { file = path; }

    public static synchronized void write(String line) {
        Path f = file;
        if (f == null) return;
        try {
            Files.writeString(f, LocalDateTime.now().format(TIME) + " " + line.replace('\n', ' ') + "\n",
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // 로그 실패로 게임을 멈추지 않는다.
        }
    }
}
