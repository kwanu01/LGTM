package ai;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * OpenAI 호환 API(/v1/chat/completions). LM Studio, llama.cpp 서버, Jan, vLLM, KoboldCpp 가 이 방식으로 말한다.
 * JSON 스키마는 response_format 으로 싣고, 서버가 받지 않으면(HTTP 400) 그 뒤로는 빼고 보낸다. 프롬프트가 JSON 을 요구하므로 대개 그대로 돈다.
 * 생각을 먼저 쓰는 모델의 <think>…</think> 와 코드 블록 표시는 떼어 낸다.
 */
final class OpenAiApi implements ChatApi {
    private static final Pattern THINK = Pattern.compile("(?s)<think>.*?</think>");
    private static final Pattern FENCE = Pattern.compile("(?s)^\\s*```(?:json)?\\s*(.*?)\\s*```\\s*$");

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final String name;
    private final URI chat;
    private final String model;
    private volatile boolean schema = true;

    OpenAiApi(String name, String baseUrl, String model) throws IOException {
        this.name = name;
        this.model = model;
        try {
            chat = URI.create(v1(baseUrl) + "/chat/completions");
            if (chat.getHost() == null || !List.of("http", "https").contains(chat.getScheme()))
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException e) {
            throw new IOException("설정에서 LLM 접속 주소를 확인해 주세요.");
        }
    }

    /** "http://localhost:1234", ".../v1", ".../v1/" 모두 ".../v1"로. */
    static String v1(String baseUrl) {
        String b = baseUrl.strip().replaceFirst("/+$", "");
        return b.endsWith("/v1") ? b : b + "/v1";
    }

    @Override
    public String name() { return name; }

    @Override
    public String model() { return model; }

    @Override
    public Map<String, Object> body(List<Map<String, String>> messages, Map<String, ?> format, Map<String, ?> options) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("stream", false);
        if (options != null) {
            if (options.get("temperature") != null) payload.put("temperature", options.get("temperature"));
            if (options.get("top_p") != null) payload.put("top_p", options.get("top_p"));
            if (options.get("num_predict") != null) payload.put("max_tokens", options.get("num_predict"));
        }
        if (format != null && schema)
            payload.put("response_format", Map.of("type", "json_schema",
                "json_schema", Map.of("name", "reply", "strict", true, "schema", format)));
        return payload;
    }

    @Override
    public String chat(Map<String, Object> payload, long timeoutMs) throws IOException, InterruptedException {
        var response = send(payload, timeoutMs);
        if (response.statusCode() == 400 && payload.containsKey("response_format")) {
            // JSON 스키마를 받지 않는 서버. 이번 요청부터 빼고 보낸다.
            schema = false;
            var plain = new LinkedHashMap<>(payload);
            plain.remove("response_format");
            response = send(plain, timeoutMs);
        }
        if (response.statusCode() == 404)
            throw new MissingModel(name + "에서 " + model + " 모델을 찾지 못했습니다. 설정의 모델 이름을 확인해 주세요.");
        if (response.statusCode() != 200)
            throw new IOException(name + " 요청에 실패했습니다 (HTTP " + response.statusCode() + ").");
        var reply = Json.object(response.body());
        if (reply.get("choices") instanceof List<?> choices && !choices.isEmpty()
            && choices.getFirst() instanceof Map<?, ?> c && c.get("message") instanceof Map<?, ?> msg
            && msg.get("content") instanceof String text)
            return clean(text);
        if (reply.containsKey("error")) throw new IOException(name + "가 생성을 중단했습니다.");
        return "";
    }

    /** 생각 블록과 코드 블록 표시를 뗀다. */
    static String clean(String text) {
        String s = THINK.matcher(text).replaceAll("").strip();
        var m = FENCE.matcher(s);
        return m.matches() ? m.group(1).strip() : s;
    }

    private HttpResponse<String> send(Map<String, Object> payload, long timeoutMs) throws IOException, InterruptedException {
        var post = HttpRequest.newBuilder(chat).timeout(Duration.ofMillis(Math.max(1, timeoutMs)))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(Json.write(payload), StandardCharsets.UTF_8)).build();
        try {
            return client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpConnectTimeoutException | ConnectException e) {
            throw new Unreachable(name + "에 연결할 수 없습니다. 접속 주소와 실행 상태를 확인해 주세요.", e);
        } catch (HttpTimeoutException e) {
            throw new IOException(name + " 응답 시간이 초과됐습니다.", e);
        } catch (IOException e) {
            if (e.getCause() instanceof ConnectException)
                throw new Unreachable(name + "에 연결할 수 없습니다. 접속 주소와 실행 상태를 확인해 주세요.", e);
            throw new IOException(name + " 연결이 끊겼습니다.", e);
        }
    }

    /** 모델을 올리는 요청: 한 글자만 쓰게 한다. LM Studio 처럼 첫 요청에 모델을 올리는 서버가 첫 턴에서 시간을 넘기지 않게 한다. */
    @Override
    public Map<String, Object> loadBody(Map<String, Object> options) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("model", model);
        payload.put("messages", List.of(Map.of("role", "user", "content", "안녕하세요")));
        payload.put("stream", false);
        payload.put("max_tokens", 1);
        return payload;
    }
}
