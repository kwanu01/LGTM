package ai;

import core.Grade;
import core.InterviewSession;
import core.Selection;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import model.Interviewee;
import model.Scenario;
import model.Story;

/** 대사를 만드는 쪽. Ollama 든 기본 대사든 같은 호출로 쓴다 (문서 03 §3-1). */
public interface LlmClient {
    /** 지원자 대사 1개. 실패하면 Optional.empty() — 호출부는 대체 대사를 쓴다. */
    Optional<Reply> say(InterviewSession s, String playerLine, Directive d);

    /** 보고서 한 줄 평. 실패하면 empty — 호출부는 등급별 고정 문장을 쓴다. */
    Optional<String> comment(List<String> facts, Grade grade);

    /** 모델 예열. 실패해도 무시한다. */
    void warmUp();

    /**
     * 표에서 조합한 지원자(skeleton)의 역할·진위·성격을 그대로 두고 내용을 새로 쓴 지원자 한 명.
     * 실패하면 empty — 호출부는 한 번 더 시도하고, 그래도 안 되면 표의 지원자를 쓴다. 기본 대사 모드는 늘 empty.
     */
    default Optional<Interviewee> applicant(Scenario s, Interviewee skeleton, List<Interviewee> others) {
        return Optional.empty();
    }

    /** 지원자를 새로 쓸 수 있는가. 쓸 수 있으면 표의 같은 진실·이력서를 두 자리에 뼈대로 써도 된다. */
    default boolean writes() { return false; }
    /** 90일 이야기(채용자 6줄, 탈락자 3줄씩, 한 줄 평). 실패하면 empty — 호출부는 미리 쓴 문장과 한 줄 평 호출로 돌아간다. */
    default Optional<Story> story(StoryWriter.Plan plan) { return Optional.empty(); }

    /** 90일 이야기. 미리 써 둔 지원자는 채용 결과(sel)를 보고 묶음의 이야기를 고른다. 나머지는 plan 만 쓴다. */
    default Optional<Story> story(Selection sel, StoryWriter.Plan plan) { return story(plan); }

    /**
     * 이 배경의 면접에 앉힐 3인을 통째로 정한다(미리 써 둔 지원자). empty 면 여느 때처럼 표에서 뼈대를 짜고 모델이 쓴다.
     * 정한 3인은 모델이 다시 쓰지 않는다.
     */
    default Optional<List<Interviewee>> lineup(model.Scenario s, Random r) { return Optional.empty(); }

    /** 화면에 한 번 띄울 안내(예: 모델 연결 없음). 읽으면 비워진다. */
    default Optional<String> takeNotice() { return Optional.empty(); }
}
