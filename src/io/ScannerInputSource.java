package io;

import java.io.PrintStream;
import java.util.Optional;
import java.util.Scanner;

/** Scanner 로 한 줄씩 받는다 (--plain, Windows 콘솔, 파이프). 과제 요구사항의 기본 경로. */
public final class ScannerInputSource implements InputSource {
    private final Scanner scanner;
    private final PrintStream out;

    public ScannerInputSource(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    @Override
    public Optional<String> readLine(String prompt) {
        if (!prompt.isEmpty()) {
            out.print(prompt);
            out.flush();
        }
        return scanner.hasNextLine() ? Optional.of(scanner.nextLine()) : Optional.empty();
    }
}
