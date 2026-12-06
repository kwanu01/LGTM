package io;

import java.util.Optional;

/** 한 줄 입력. 입력이 끝났으면(EOF) empty, 빈 Enter 는 "" 을 돌려준다. */
public interface InputSource {
    Optional<String> readLine(String prompt);
}
