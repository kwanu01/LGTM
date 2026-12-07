package ai;

import model.Lang;
import core.GameConfig;
import core.GameLog;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 게임을 켤 때 붙을 로컬 LLM 을 고른다.
 * auto 는 설정의 Ollama(모델이 설치되어 있을 때) → OpenAI 호환 서버(설정한 주소, 없으면 LM Studio·llama.cpp·Jan 의 기본 주소) 순서로 찾는다.
 * 아무것도 없으면 empty 이고, 게임은 미리 써 둔 지원자로 돈다. ollama·openai 로 정하면 찾지 않고 그 서버에 붙는다.
 */
public final class LlmFinder {
    private LlmFinder() {}

    /** OpenAI 호환 서버의 흔한 기본 주소. */
    public static final List<Candidate> COMMON = List.of(
        new Candidate("LM Studio", "http://localhost:1234"),
        new Candidate("llama.cpp", "http://localhost:8080"),
        new Candidate("Jan", "http://localhost:1337"));

    public record Candidate(String name, String url) {}

    /** 찾은 결과. api 가 없으면 notice 가 그 까닭이다(예: Ollama 는 켜져 있는데 모델이 없음). */
    public record Found(Optional<ChatApi> api, java.util.function.Supplier<String> text) {
        public Found(Optional<ChatApi> api, String notice) { this(api, () -> notice); }

        /** 지금 언어의 안내. 타이틀에서 언어를 바꿔도 띄울 때의 언어로 나온다. */
        public String notice() { return text.get(); }
    }

    private static String compatible() { return Lang.t("OpenAI 호환 서버", "OpenAI-compatible server"); }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(600)).build();

    public static Found find(GameConfig cfg) {
        return find(cfg, cfg.openaiUrl().isBlank() ? COMMON : List.of(new Candidate(compatible(), cfg.openaiUrl())));
    }

    /** candidates 는 auto 일 때 찾아볼 OpenAI 호환 서버. 검사에서는 임시 서버 주소를 넘긴다. */
    public static Found find(GameConfig cfg, List<Candidate> candidates) {
        try {
            switch (cfg.api()) {
                case OFFLINE -> {
                    return new Found(Optional.empty(), "");
                }
                case OLLAMA -> {
                    return new Found(Optional.of(new Ollama(cfg.ollamaUrl(), cfg.model())), "");
                }
                case OPENAI -> {
                    var c = cfg.openaiUrl().isBlank() ? candidates : List.of(new Candidate(compatible(), cfg.openaiUrl()));
                    for (var x : c) {
                        var model = openaiModel(x.url(), cfg.openaiModel());
                        if (model.isPresent()) return new Found(Optional.of(new OpenAiApi(x.name(), x.url(), model.get())), "");
                    }
                    // 서버가 아직 안 켜졌어도 설정대로 붙는다. 연결이 안 되면 게임 중에 미리 쓴 지원자로 넘어간다.
                    var x = c.getFirst();
                    String model = cfg.openaiModel().isBlank() ? "default" : cfg.openaiModel();
                    return new Found(Optional.of(new OpenAiApi(x.name(), x.url(), model)), "");
                }
                default -> {
                    return auto(cfg, candidates);
                }
            }
        } catch (IOException e) {
            GameLog.write("llm-find " + e.getMessage());
            return new Found(Optional.empty(), e.getMessage());
        }
    }

    private static Found auto(GameConfig cfg, List<Candidate> candidates) throws IOException {
        var installed = ollamaModels(cfg.ollamaUrl());
        if (installed.isPresent() && has(installed.get(), cfg.model())) {
            GameLog.write("llm-find ollama " + cfg.model());
            return new Found(Optional.of(new Ollama(cfg.ollamaUrl(), cfg.model())), "");
        }
        for (var c : candidates) {
            var model = openaiModel(c.url(), cfg.openaiModel());
            if (model.isPresent()) {
                GameLog.write("llm-find openai " + c.name() + " " + c.url() + " " + model.get());
                String name = c.name(), m = model.get();
                return new Found(Optional.of(new OpenAiApi(name, c.url(), m)),
                    () -> Lang.t(name + "의 " + m + " 모델로 진행합니다.", "Using the " + m + " model on " + name + "."));
            }
        }
        GameLog.write("llm-find none ollama=" + installed.map(List::toString).orElse("off"));
        String m = cfg.model();
        boolean ollama = installed.isPresent();
        return new Found(Optional.empty(), () -> ollama
            ? Lang.t("이 PC의 Ollama에 " + m + " 모델이 없어 미리 써 둔 지원자로 진행합니다. 설치: ollama pull " + m,
                "This PC's Ollama doesn't have the " + m + " model, so the pre-written applicants take over. To install: ollama pull " + m)
            : Lang.t("로컬 LLM을 찾지 못해 미리 써 둔 지원자로 진행합니다.",
                "No local LLM found, so the pre-written applicants take over."));
    }

    /** "gemma4:12b"는 "gemma4:12b"와 같고, 태그 없는 이름은 ":latest"와 같다. */
    static boolean has(List<String> installed, String model) {
        String want = model.contains(":") ? model : model + ":latest";
        return installed.stream().anyMatch(m -> m.equals(model) || m.equals(want));
    }

    /** Ollama 에 설치된 모델 이름. Ollama 가 꺼져 있으면 empty. */
    static Optional<List<String>> ollamaModels(String baseUrl) {
        var body = get(baseUrl.strip().replaceFirst("/+$", "") + "/api/tags");
        if (body.isEmpty()) return Optional.empty();
        try {
            var names = new ArrayList<String>();
            if (Json.object(body.get()).get("models") instanceof List<?> list)
                for (Object o : list) if (o instanceof Map<?, ?> m && m.get("name") instanceof String n) names.add(n);
            return Optional.of(names);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** OpenAI 호환 서버가 알려 주는 모델 가운데 쓸 것: want 가 있으면 그것, 없으면 첫 모델. 서버가 없거나 모델이 없으면 empty. */
    static Optional<String> openaiModel(String baseUrl, String want) {
        var body = get(OpenAiApi.v1(baseUrl) + "/models");
        if (body.isEmpty()) return Optional.empty();
        try {
            var ids = new ArrayList<String>();
            if (Json.object(body.get()).get("data") instanceof List<?> list)
                for (Object o : list) if (o instanceof Map<?, ?> m && m.get("id") instanceof String id) ids.add(id);
            if (ids.isEmpty()) return Optional.empty();
            if (!want.isBlank()) return ids.contains(want) ? Optional.of(want) : Optional.empty();
            return Optional.of(ids.getFirst());
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static Optional<String> get(String url) {
        try {
            var req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMillis(1500)).GET().build();
            var res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return res.statusCode() == 200 ? Optional.of(res.body()) : Optional.empty();
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }
}
