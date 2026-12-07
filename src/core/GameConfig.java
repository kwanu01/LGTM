package core;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import model.Tone;

/**
 * 튜닝 상수와 실행 설정을 한곳에 모은다 (문서 01 §13). 밸런스는 static final 값만 고치면 된다.
 * 실행 설정(Ollama 주소·모델 등)은 lgtm.properties 와 환경 변수에서 읽는다.
 */
public final class GameConfig {
    // 면접
    public static final int TURNS_PER_APPLICANT = 6;
    public static final int START_TENSION = 10;
    public static final int START_TRUST = 50;
    /** 프롬프트의 [최근 대화]에 넣는 마디 수. 이번 말까지 면접관의 말 네 마디가 들어간다. */
    public static final int RECENT_EXCHANGES = 3;

    // 태도 경계 (문서 02 §7-1)
    public static final int TENSION_CALM_MAX = 30;
    public static final int TENSION_NERVOUS_MAX = 60;
    public static final int TENSION_PANIC_MAX = 85;
    public static final int HYSTERESIS = 6;
    public static final int ANGRY_TURNS = 2;
    public static final int ANGRY_SELF_ESTEEM = 70;
    public static final int ANGRY_TRUST_BELOW = 40;
    public static final double WALKOUT_CHANCE = 0.15;

    // 발화 유형별 델타 (문서 02 §7-2). 압박성 상승분은 성격의 저항(pressureResist)으로 나눈다.
    /** 긴장 상승 전체 배율. 전원이 무너지면 0.8 로 낮춘다. */
    public static final double TENSION_SCALE = 1.0;
    public static final int PROBE_LIE_FIRST = 20, PROBE_LIE_AGAIN = 32;
    public static final int PROBE_TRUE_FIRST = -5, PROBE_TRUE_AGAIN = 15;
    public static final int PROBE_MISS = 5;
    public static final int PRESSURE_WITH_EVIDENCE = 25, PRESSURE_WITHOUT = 15;
    public static final int BLUFF_HIT = 25, BLUFF_MISS = 5;
    public static final int BAIT = -12;
    public static final int IDLE = 3;
    public static final int TRUST_PROBE_LIE = -10, TRUST_PROBE_TRUE_FIRST = 10, TRUST_PROBE_TRUE_AGAIN = -5;
    public static final int TRUST_PRESSURE_WITH = -10, TRUST_PRESSURE_WITHOUT = -20;
    public static final int TRUST_BLUFF_HIT = -5, TRUST_BLUFF_MISS = -15;
    public static final int TRUST_BAIT = 18;
    /** 위법 소지 질문(채용절차법 제4조의3): 긴장은 조금, 신뢰는 크게 깎인다. 자존감이 높으면 화를 낸다. */
    public static final int ILLEGAL_TENSION = 8, TRUST_ILLEGAL = -15;
    /** 사실인 주장에 대한 첫 꼬리질문: 지원자는 기꺼이 더 말하고 조금 풀린다. 두 번째부터는 되풀이(PROBE_TRUE_AGAIN). */
    public static final int FOLLOW_TRUE = -3, TRUST_FOLLOW_TRUE = 5;

    // 배경·기괴 변주 확률 (문서 01 §9-3)
    public static final double QUIRK_BASE = 0.15;
    public static final double QUIRK_SECRET = 0.25;
    public static final double QUIRK_FIRST_ROUND = 0.08;
    public static final double QUIRK_LATE = 0.18;
    public static final double SECRET_EARLY = 0.35;
    public static final double SECRET_LATE = 0.45;
    public static final double KNOWS_IN_SECRET = 0.70;
    public static final double KNOWS_IN_MUNDANE = 0.15;
    public static final double BASE_HONEST = 0.70;
    public static final double TRAP_PRIMARY = 0.70;
    /**
     * 역할 구성 비율(2026-12-05 사용자 선택): 기본 1·1·1이 60%, 부풀린 이력 둘 15%, 숨은 적임자 둘 10%,
     * 숨은 적임자 없음(부풀린 이력 하나 + 무난 둘) 10%, 나머지 5%는 셋 모두 무난한 지원자.
     */
    public static final double MIX_STANDARD = 0.60, MIX_TWO_TRAPS = 0.15, MIX_TWO_GEMS = 0.10, MIX_NO_GEM = 0.10;
    /**
     * 나이가 눈에 띄는 지원자(2026-12-05 사용자 선택: 다섯 판에 한 명쯤). 판마다 이 확률로 한 자리가 미성년자나 60–70대가 된다.
     * 미성년자가 나올 수 있는 일터이고 부풀린 이력 자리가 있으면 반반, 아니면 60–70대다. 60–70대는 모델이 서류를 쓸 때만 나온다.
     */
    public static final double NOTABLE_AGE_CHANCE = 0.20;
    /** 채용자의 우연 사건이 그 일터의 사건(IncidentData)이 될 확률. 나머지는 일반 사건이다. */
    public static final double INCIDENT_CHANCE = 0.50;

    // 등급 (문서 01 §8-2)
    /** 등급 가중. 문서 01의 통찰(30%)은 면접이 거짓말 탐지가 아니라는 사용자 판단으로 뺐다(2026-12-05). */
    public static final double W_MATCH = 0.65, W_STABILITY = 0.35;
    public static final int BROKEN_HIRE_PENALTY = 40, ANGRY_HIRE_PENALTY = 20, IDLE_PENALTY = 5;
    /** 채용 뒤 법 문제(미성년자 채용, 영업정지·경찰·노동청·감찰 조사로 번진 일터 사건). 둘 다 있어도 한 번만 깎는다. */
    public static final int LEGAL_PENALTY = 30;
    /** 채용자 진실과 realNeed 의 부분 일치 가중. */
    public static final int MATCH_GEM = 100, MATCH_GEM_OFF = 60, MATCH_NEUTRAL_FIT = 70, MATCH_NEUTRAL = 45, MATCH_DEFECT = 0;

    // LLM
    public static final double TEMPERATURE = 0.7;
    public static final double TOP_P = 0.9;
    public static final int COMMENT_PREDICT = 40;
    public static final double COMMENT_TEMPERATURE = 0.8;
    public static final int PLAYER_LINE_MAX = 200;
    public static final int REPLY_MAX = 120;
    /** 영어 대사의 최대 길이. 한국어 60자 안팎(2문장)에 맞먹는 영어 30단어 안팎이 들어간다. */
    public static final int REPLY_MAX_EN = 240;

    // 지원자 생성. 한 명에 프롬프트 약 880–960토큰 + 출력 약 400–490토큰, gemma4:12b 기준 약 5초(2026-12-06 실측).
    public static final double APPLICANT_TEMPERATURE = 0.9;
    public static final int APPLICANT_PREDICT = 1000;
    public static final long APPLICANT_TIMEOUT_MS = 40_000;
    /** 한 자리에 시도하는 횟수. 다 실패하면 표의 지원자. */
    public static final int APPLICANT_ATTEMPTS = 2;
    /** 배정 화면을 넘긴 뒤 생성을 기다리는 최대 시간. 넘으면 못 끝낸 자리는 표의 지원자. */
    public static final long CASTING_WAIT_MS = 60_000;
    /** 대기 화면 진행 막대: 다시 그리는 간격, 다 받은 뒤 보여 주는 시간, 받은 사람이 없을 때 어림하는 한 사람 시간. */
    public static final long LOADING_FRAME_MS = 200, LOADING_DONE_MS = 600, APPLICANT_GUESS_MS = 4_500;

    // 90일 이야기. 프롬프트 약 1480토큰 + 출력 약 280토큰, 약 4초(2026-12-06 실측). num_ctx 2048 안에서 출력 자리는 약 550토큰이다.
    public static final double STORY_TEMPERATURE = 0.9;
    public static final int STORY_PREDICT = 700;
    public static final long STORY_TIMEOUT_MS = 30_000;
    /** 이야기가 검사에 걸릴 때 다시 쓰는 횟수까지 포함한 시도 수. */
    public static final int STORY_ATTEMPTS = 2;

    public static double secretChance(int round) {
        if (round <= 1) return 0;
        return round <= 3 ? SECRET_EARLY : SECRET_LATE;
    }

    /** 라운드당 기괴 변주가 붙을 확률. 한 곳에서만 계산한다. */
    public static double quirkChance(int round, Tone tone) {
        if (tone == Tone.SECRET) return QUIRK_SECRET;
        if (round <= 1) return QUIRK_FIRST_ROUND;
        return round <= 3 ? QUIRK_BASE : QUIRK_LATE;
    }

    // 실행 설정

    /** 붙을 로컬 LLM: 켜져 있는 것을 찾음, Ollama, OpenAI 호환 서버, 미리 쓴 지원자만. */
    public enum Api { AUTO, OLLAMA, OPENAI, OFFLINE }

    private final String ollamaUrl;
    private final String model;
    private final long timeoutMs;
    private final int numCtx;
    private final int numPredict;
    private final Api api;
    private final String openaiUrl;
    private final String openaiModel;

    public GameConfig(String ollamaUrl, String model, long timeoutMs, int numCtx, int numPredict) {
        this(ollamaUrl, model, timeoutMs, numCtx, numPredict, Api.AUTO, "", "");
    }

    public GameConfig(String ollamaUrl, String model, long timeoutMs, int numCtx, int numPredict,
                      Api api, String openaiUrl, String openaiModel) {
        this.ollamaUrl = ollamaUrl;
        this.model = model;
        this.timeoutMs = timeoutMs;
        this.numCtx = numCtx;
        this.numPredict = numPredict;
        this.api = api;
        this.openaiUrl = openaiUrl == null ? "" : openaiUrl;
        this.openaiModel = openaiModel == null ? "" : openaiModel;
    }

    public static GameConfig defaults() {
        return new GameConfig("http://localhost:11434", "gemma4:12b", 8000, 2048, 90);
    }

    public static GameConfig load(Path file, Map<String, String> env) throws IOException {
        var p = new Properties();
        if (file != null && Files.isRegularFile(file))
            try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { p.load(in); }
        var d = defaults();
        String url = pick(env.get("LGTM_OLLAMA_URL"), p.getProperty("ollama.url"), d.ollamaUrl);
        String model = pick(env.get("LGTM_MODEL"), p.getProperty("ollama.model"), d.model);
        try {
            long timeout = Long.parseLong(pick(null, p.getProperty("llm.timeout.ms"), "" + d.timeoutMs));
            int ctx = Integer.parseInt(pick(null, p.getProperty("llm.num.ctx"), "" + d.numCtx));
            int predict = Integer.parseInt(pick(null, p.getProperty("llm.num.predict"), "" + d.numPredict));
            String apiText = pick(env.get("LGTM_LLM_API"), p.getProperty("llm.api"), "auto");
            Api api;
            try {
                api = Api.valueOf(apiText.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IOException("설정 파일의 llm.api 는 auto, ollama, openai, offline 중 하나여야 합니다: " + apiText);
            }
            String openaiUrl = pick(env.get("LGTM_OPENAI_URL"), p.getProperty("openai.url"), "");
            String openaiModel = pick(env.get("LGTM_OPENAI_MODEL"), p.getProperty("openai.model"), "");
            return new GameConfig(url, model, timeout, ctx, predict, api, openaiUrl, openaiModel);
        } catch (NumberFormatException e) {
            throw new IOException("설정 파일의 숫자 값을 확인해 주세요: " + e.getMessage());
        }
    }

    private static String pick(String env, String prop, String fallback) {
        if (env != null && !env.isBlank()) return env.strip();
        if (prop != null && !prop.isBlank()) return prop.strip();
        return fallback;
    }

    public GameConfig withTimeout(long ms) {
        return new GameConfig(ollamaUrl, model, ms, numCtx, numPredict, api, openaiUrl, openaiModel);
    }

    public GameConfig withApi(Api a) {
        return new GameConfig(ollamaUrl, model, timeoutMs, numCtx, numPredict, a, openaiUrl, openaiModel);
    }

    public String ollamaUrl() { return ollamaUrl; }
    public String model() { return model; }
    public long timeoutMs() { return timeoutMs; }
    public int numCtx() { return numCtx; }
    public int numPredict() { return numPredict; }
    public Api api() { return api; }
    /** OpenAI 호환 서버 주소. 비어 있으면 auto 가 흔한 주소(LM Studio, llama.cpp, Jan)를 차례로 찾는다. */
    public String openaiUrl() { return openaiUrl; }
    /** OpenAI 호환 서버의 모델. 비어 있으면 서버가 알려 주는 첫 모델. */
    public String openaiModel() { return openaiModel; }
}
