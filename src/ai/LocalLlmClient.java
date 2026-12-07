package ai;

import model.Lang;
import core.GameConfig;
import core.GameLog;
import core.Grade;
import core.InterviewSession;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import model.Interviewee;
import model.Scenario;
import model.Story;

/**
 * 로컬 LLM 서버로 대사를 받는다. 서버와 말하는 방식은 ChatApi 가 맡는다(Ollama 고유 API, OpenAI 호환 API).
 * 턴당 호출 1회, 출력은 {"state","line"} 뿐. 연결이 거부되거나 모델이 없으면 기본 대사 모드로 넘어가고, 화면에 한 번 알린다.
 */
public final class LocalLlmClient implements LlmClient {
    private final ChatApi ollama;
    private final GameConfig cfg;
    private final StubLlmClient stub = new StubLlmClient();
    private volatile boolean offline;
    private volatile String notice;

    /** 설정의 Ollama 주소와 모델로 붙는다. */
    public LocalLlmClient(GameConfig cfg) throws IOException {
        this(cfg, new Ollama(cfg.ollamaUrl(), cfg.model()));
    }

    public LocalLlmClient(GameConfig cfg, ChatApi api) {
        this.cfg = cfg;
        this.ollama = api;
    }

    /** 붙은 서버 이름과 모델. 기록과 안내에 쓴다. */
    public String describe() { return ollama.name() + " " + ollama.model(); }

    private static final Map<String, Object> REPLY_SCHEMA = Map.of(
        "type", "object",
        "properties", Map.of(
            "state", Map.of("type", "string", "enum", List.of("CALM", "NERVOUS", "PANIC", "ANGRY", "BROKEN")),
            "line", Map.of("type", "string")),
        "required", List.of("state", "line"));

    /** 요청 본문 (문서 02 §8-6). 검사에서 그대로 확인한다. */
    public Map<String, Object> turnBody(InterviewSession s, String playerLine, Directive d) {
        return turnBody(PromptBuilder.Turn.of(s, d, playerLine));
    }

    public Map<String, Object> turnBody(PromptBuilder.Turn t) {
        var messages = List.of(
            Map.of("role", "system", "content", PromptBuilder.buildTurn(t)),
            Map.of("role", "user", "content", PromptBuilder.userMessage(t.playerLine())));
        var options = new LinkedHashMap<String, Object>();
        options.put("temperature", GameConfig.TEMPERATURE);
        options.put("top_p", GameConfig.TOP_P);
        options.put("num_ctx", cfg.numCtx());
        options.put("num_predict", cfg.numPredict());
        return ollama.body(messages, REPLY_SCHEMA, options);
    }

    @Override
    public Optional<Reply> say(InterviewSession s, String playerLine, Directive d) {
        if (offline) return stub.say(s, playerLine, d);
        var reply = say(PromptBuilder.Turn.of(s, d, playerLine));
        return offline ? stub.say(s, playerLine, d) : reply;
    }

    /** 세션 없이 대사 한 줄. 게임의 턴과 미리 쓴 지원자를 만드는 도구가 같이 쓴다. 실패하면 empty. */
    public Optional<Reply> say(PromptBuilder.Turn t) {
        if (offline) return Optional.empty();
        long start = System.nanoTime();
        try {
            String raw = call(turnBody(t));
            long ms = (System.nanoTime() - start) / 1_000_000;
            var reply = ReplyParser.parse(raw);
            GameLog.write("say " + ms + "ms " + t.who().code() + " " + t.directive() + " " + t.state()
                + (reply.isEmpty() ? " PARSE-FAIL raw=" : " ok raw=") + raw);
            return reply;
        } catch (LlmException e) {
            if (e.unreachable()) goOffline(e);
            else GameLog.write("say-fail " + e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> comment(List<String> facts, Grade grade) {
        if (offline) return Optional.empty();
        var options = Map.<String, Object>of("temperature", GameConfig.COMMENT_TEMPERATURE,
            "num_ctx", cfg.numCtx(), "num_predict", GameConfig.COMMENT_PREDICT);
        var messages = List.of(Map.of("role", "user", "content", PromptBuilder.buildComment(facts, grade.name())));
        try {
            String raw = call(ollama.body(messages, null, options));
            GameLog.write("comment raw=" + raw);
            return ReplyParser.parseComment(raw);
        } catch (LlmException e) {
            if (e.unreachable()) goOffline(e);
            else GameLog.write("comment-fail " + e.getMessage());
            return Optional.empty();
        }
    }

    /** 지원자 생성 요청 본문. num_ctx 는 턴과 같아야 모델을 다시 올리지 않는다. */
    public Map<String, Object> applicantBody(Scenario s, Interviewee skeleton, List<Interviewee> others) {
        var options = new LinkedHashMap<String, Object>();
        options.put("temperature", GameConfig.APPLICANT_TEMPERATURE);
        options.put("top_p", GameConfig.TOP_P);
        options.put("num_ctx", cfg.numCtx());
        options.put("num_predict", GameConfig.APPLICANT_PREDICT);
        var messages = List.of(Map.of("role", "user", "content", ApplicantWriter.prompt(s, skeleton, others)));
        return ollama.body(messages, ApplicantWriter.schemaNow(), options);
    }

    @Override
    public Optional<Interviewee> applicant(Scenario s, Interviewee skeleton, List<Interviewee> others) {
        if (offline) return Optional.empty();
        long start = System.nanoTime();
        try {
            String raw = call(applicantBody(s, skeleton, others), GameConfig.APPLICANT_TIMEOUT_MS);
            long ms = (System.nanoTime() - start) / 1_000_000;
            try {
                var who = ApplicantWriter.build(raw, s, skeleton, others);
                GameLog.write("applicant " + ms + "ms " + skeleton.code() + " " + skeleton.role() + " ok raw=" + raw);
                return Optional.of(who);
            } catch (ApplicantWriter.Reject e) {
                GameLog.write("applicant " + ms + "ms " + skeleton.code() + " " + skeleton.role()
                    + " REJECT " + e.getMessage() + " raw=" + raw);
                return Optional.empty();
            }
        } catch (LlmException e) {
            if (e.unreachable()) goOffline(e);
            else GameLog.write("applicant-fail " + skeleton.code() + " " + e.getMessage());
            return Optional.empty();
        }
    }

    /** 90일 이야기 요청 본문. num_ctx 는 턴과 같다. */
    public Map<String, Object> storyBody(StoryWriter.Plan plan) {
        var options = new LinkedHashMap<String, Object>();
        options.put("temperature", GameConfig.STORY_TEMPERATURE);
        options.put("top_p", GameConfig.TOP_P);
        options.put("num_ctx", cfg.numCtx());
        options.put("num_predict", GameConfig.STORY_PREDICT);
        var messages = List.of(Map.of("role", "user", "content", plan.prompt()));
        return ollama.body(messages, StoryWriter.SCHEMA, options);
    }

    /** 검사에 걸리면 한 번 더 쓴다(약 2초). 그래도 안 되면 보고서는 미리 쓴 문장으로 돌아간다. */
    @Override
    public boolean writes() { return !offline; }

    @Override
    public Optional<Story> story(StoryWriter.Plan plan) {
        for (int attempt = 0; attempt < GameConfig.STORY_ATTEMPTS && !offline; attempt++) {
            long start = System.nanoTime();
            try {
                String raw = call(storyBody(plan), GameConfig.STORY_TIMEOUT_MS);
                long ms = (System.nanoTime() - start) / 1_000_000;
                try {
                    var story = StoryWriter.build(raw, plan);
                    GameLog.write("story " + ms + "ms ok events=" + plan.events() + " raw=" + raw);
                    return Optional.of(story);
                } catch (ApplicantWriter.Reject e) {
                    GameLog.write("story " + ms + "ms REJECT " + e.getMessage() + " raw=" + raw);
                }
            } catch (LlmException e) {
                if (e.unreachable()) goOffline(e);
                else GameLog.write("story-fail " + e.getMessage());
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private String call(Map<String, Object> body) throws LlmException { return call(body, cfg.timeoutMs()); }

    /** HTTP 실패를 LlmException 하나로 모은다. 게임 쪽은 이 예외만 알면 된다. */
    private String call(Map<String, Object> body, long timeoutMs) throws LlmException {
        try {
            return ollama.chat(body, timeoutMs);
        } catch (ChatApi.Unreachable | ChatApi.MissingModel e) {
            throw new LlmException(e.getMessage(), e, true);
        } catch (IOException e) {
            throw new LlmException(e.getMessage(), e, false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("중단됨", e, false);
        }
    }

    /** 예열 요청 본문. 턴 요청과 같은 num_ctx를 실어야 첫 턴에서 모델을 다시 올리지 않는다. */
    public Map<String, Object> warmUpBody() {
        return ollama.loadBody(Map.of("num_ctx", cfg.numCtx()));
    }

    /** 모델을 메모리에 올린다. 백그라운드에서 돌고, 성공하면 기본 대사 모드를 푼다. */
    @Override
    public void warmUp() {
        Thread.ofPlatform().daemon().name("lgtm-warmup").start(() -> {
            try {
                long start = System.nanoTime();
                ollama.chat(warmUpBody(), 90_000);
                offline = false;
                GameLog.write("warmup " + (System.nanoTime() - start) / 1_000_000 + "ms model=" + ollama.model());
            } catch (ChatApi.Unreachable | ChatApi.MissingModel e) {
                goOffline(new LlmException(e.getMessage(), e, true));
            } catch (IOException e) {
                GameLog.write("warmup-fail " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private void goOffline(LlmException e) {
        String m = ollama.model(), n = ollama.name();
        if (!offline) notice = e.getCause() instanceof ChatApi.MissingModel
            ? (ollama instanceof Ollama
                ? Lang.t("이 PC에 " + m + " 모델이 없어 기본 대사로 진행합니다. 설치: ollama pull " + m,
                    "The " + m + " model isn't on this PC, so built-in lines are used. To install: ollama pull " + m)
                : Lang.t(n + "에 " + m + " 모델이 없어 기본 대사로 진행합니다.",
                    n + " doesn't have the " + m + " model, so built-in lines are used."))
            : Lang.t(n + "에 연결하지 못해 기본 대사로 진행합니다.", "Couldn't connect to " + n + ", so built-in lines are used.");
        offline = true;
        GameLog.write("offline " + e.getMessage());
    }

    @Override
    public Optional<String> takeNotice() {
        String n = notice;
        notice = null;
        return Optional.ofNullable(n);
    }

    public boolean offline() { return offline; }
}
