package io;

import core.GameLog;
import java.io.IOException;
import java.util.Optional;

/**
 * Windows 콘솔 준비: 화면 제어 문자(VT), UTF-8 코드 페이지, 창 크기.
 * 구현은 JDK 22 이상에서만 불러올 수 있는 WinConsole 하나라서 이름으로 찾아 부른다.
 * Mac·Linux 터미널은 준비할 것이 없고, 창 크기만 ttySize()로 읽는다.
 */
public interface ConsoleSetup {
    /** 화면 제어 문자를 켰는가. 못 켰으면 줄 출력으로 돈다. */
    boolean vt();

    /** 지금 창 크기 {열, 행}. 모르면 {0, 0}. */
    int[] size();

    /**
     * 전체 화면으로 그리기 전에 창을 정돈한다:
     * 클릭하면 출력이 멈추는 선택 모드를 끄고, 게임만 쓰는 창이면 스크롤바를 없앤다. 글꼴은 바꾸지 않는다.
     */
    default void fullScreen() {}

    /** 콘솔 모드와 코드 페이지를 처음 상태로 돌린다. 여러 번 불러도 된다. */
    void restore();

    /** 콘솔이 아니거나 JDK 21이라 WinConsole을 불러오지 못하면 빈 값. */
    static Optional<ConsoleSetup> windows() {
        try {
            Object c = Class.forName("io.WinConsole").getMethod("open").invoke(null);
            return Optional.ofNullable((ConsoleSetup) c);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            GameLog.write("win-console " + e);
            return Optional.empty();
        }
    }

    /** Mac·Linux 터미널의 창 크기 {열, 행}(stty size). 알 수 없으면 {100, 30}. */
    static int[] ttySize() {
        try {
            var p = new ProcessBuilder("stty", "size")
                .redirectInput(ProcessBuilder.Redirect.INHERIT)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
            String[] size = new String(p.getInputStream().readAllBytes()).strip().split("\\s+");
            if (p.waitFor() == 0 && size.length == 2) {
                int rows = Integer.parseInt(size[0]), cols = Integer.parseInt(size[1]);
                if (rows > 0 && cols > 0) return new int[] {Math.min(260, cols), Math.min(120, rows)};
            }
        } catch (IOException | NumberFormatException e) {
            // stty 가 없거나 터미널이 아니다.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return new int[] {100, 30};
    }
}
