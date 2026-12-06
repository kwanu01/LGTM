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

/**
 * NextStop의 Ollama 접속부를 옮겨 온 것. 스트리밍 대신 /api/chat 단일 응답을 쓰고,
 * 요청 본문에 format(JSON 스키마)·think:false·keep_alive를 싣는다.
 */
final class Ollama implements ChatApi {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final URI chat;
    private final String model;

    Ollama(String baseUrl, String model) throws IOException {
        this.model = model;
        try {
            chat = URI.create(baseUrl.strip().replaceFirst("/+$", "") + "/api/chat");
            if (chat.getHost() == null || !List.of("http", "https").contains(chat.getScheme()))
                throw new IllegalArgumentException();
        } catch (IllegalArgumentException e) {
            throw new IOException("설정에서 Ollama 접속 주소를 확인해 주세요.");
        }
    }

    @Override
    public String name() { return "Ollama"; }

    @Override
    public String model() { return model; }

    /** 요청 본문 공통부. format 이 null 이면 자유 텍스트. */
    @Override
    public Map<String, Object> body(List<Map<String, String>> messages, Map<String, ?> format, Map<String, ?> options) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("stream", false);
        payload.put("think", false);
        payload.put("keep_alive", "30m");
        if (format != null) payload.put("format", format);
        if (options != null) payload.put("options", options);
        return payload;
    }

    /** 단일 응답을 받아 message.content 를 돌려준다. */
    @Override
    public String chat(Map<String, Object> payload, long timeoutMs) throws IOException, InterruptedException {
        var post = HttpRequest.newBuilder(chat).timeout(Duration.ofMillis(Math.max(1, timeoutMs)))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(Json.write(payload), StandardCharsets.UTF_8)).build();
        HttpResponse<String> response;
        try {
            response = client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpConnectTimeoutException | ConnectException e) {
            throw new Unreachable("Ollama에 연결할 수 없습니다. 접속 주소와 실행 상태를 확인해 주세요.", e);
        } catch (HttpTimeoutException e) {
            throw new IOException("Ollama 응답 시간이 초과됐습니다.", e);
        } catch (IOException e) {
            if (e.getCause() instanceof ConnectException)
                throw new Unreachable("Ollama에 연결할 수 없습니다. 접속 주소와 실행 상태를 확인해 주세요.", e);
            throw new IOException("Ollama 연결이 끊겼습니다.", e);
        }
        if (response.statusCode() == 404)
            throw new MissingModel("Ollama에서 " + model + " 모델을 찾지 못했습니다. 설정과 ollama list를 확인해 주세요.");
        if (response.statusCode() != 200)
            throw new IOException("Ollama 요청에 실패했습니다 (HTTP " + response.statusCode() + ").");
        var reply = Json.object(response.body());
        if (reply.containsKey("error")) throw new IOException("Ollama가 생성을 중단했습니다.");
        if (reply.get("message") instanceof Map<?, ?> msg && msg.get("content") instanceof String text)
            return text;
        return "";
    }

    /**
     * 빈 messages 요청은 모델을 메모리에 올리기만 한다. options는 턴 요청과 같아야 한다.
     * num_ctx가 다르면 Ollama가 첫 턴에서 모델을 다시 올린다.
     */
    @Override
    public Map<String, Object> loadBody(Map<String, Object> options) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("model", model);
        payload.put("messages", List.of());
        payload.put("keep_alive", "30m");
        if (options != null) payload.put("options", options);
        return payload;
    }
}
