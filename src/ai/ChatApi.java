package ai;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 로컬 LLM 서버와 말하는 방식. Ollama 고유 API(Ollama)와 OpenAI 호환 API(OpenAiApi: LM Studio, llama.cpp, Jan, vLLM 등) 두 가지다.
 * 요청 본문은 Ollama 의 이름(format, options.temperature·top_p·num_ctx·num_predict)으로 받고, 구현이 제 서버의 이름으로 옮긴다.
 */
public interface ChatApi {
    /** 연결 자체가 안 될 때. 호출부는 이 경우 기본 대사 모드로 넘어간다. */
    final class Unreachable extends IOException {
        private static final long serialVersionUID = 1L;
        public Unreachable(String message, Throwable cause) { super(message, cause); }
    }

    /** 설정한 모델이 서버에 없다(HTTP 404). 턴마다 다시 물어도 결과가 같다. */
    final class MissingModel extends IOException {
        private static final long serialVersionUID = 1L;
        public MissingModel(String message) { super(message); }
    }

    /** 화면 안내에 쓰는 서버 이름("Ollama", "LM Studio" 등). */
    String name();

    String model();

    /** 요청 본문. format 이 null 이면 자유 텍스트, 아니면 그 JSON 스키마를 따르게 한다. */
    Map<String, Object> body(List<Map<String, String>> messages, Map<String, ?> format, Map<String, ?> options);

    /** 단일 응답을 받아 대답 글을 돌려준다. */
    String chat(Map<String, Object> payload, long timeoutMs) throws IOException, InterruptedException;

    /** 모델을 메모리에 올리는 요청. options 는 턴 요청과 같아야 한다. */
    Map<String, Object> loadBody(Map<String, Object> options);
}
