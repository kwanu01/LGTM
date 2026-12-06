package ui;

import core.Round;
import io.InputSource;
import java.util.List;
import java.util.Optional;

/**
 * 게임 화면. 전체 화면 터미널(TerminalRenderer)과 줄 단위 출력(PlainScreen)이 같은 호출을 받는다.
 * 화면은 판정하지 않는다. 수치는 InterviewSession 에서 읽기만 한다.
 */
public interface Screen extends AutoCloseable {
    /** 타이틀: 큰 글자 그림과 그 아래 몇 줄. */
    void title(List<String> art, List<String> lines);

    /** 배정·선발·보고서 같은 한 장짜리 화면. */
    void page(String heading, List<String> lines);

    /** 이 글이 한 쪽에 다 들어가는가. 긴 보고서를 블록 단위로 나눌 때 쓴다. 줄 출력은 늘 들어간다. */
    default boolean fits(String heading, List<String> lines) { return true; }

    /** 지원자 서류를 기다리는 동안 진행 막대를 그린다. 같은 대기 중에 여러 번 불러 제자리에서 고친다. */
    default void loading(Loading progress) { page("", progress.lines(Loading.BAR_MAX)); }

    /** 새 면접(배경 하나, 지원자 셋)을 알린다. 머리줄에 배경이 나온다. */
    default void round(Round round) { }

    /** 라운드의 index 번째 지원자 면접 화면으로 바꾼다. */
    void interview(Round round, int index);

    void stage(String text);

    void applicant(String text);

    void player(String text);

    void notice(String text);

    /** 모델 응답을 기다리는 동안 켠다. 포트레이트가 생각 중 프레임으로 바뀐다. */
    void thinking(boolean on);

    /** 남은 질문 수와 얼굴(태도)을 다시 읽어 그린다. */
    void refresh();

    /** 입력 줄을 그리고 한 줄을 받는다. 입력이 끝났으면(EOF) empty. 빈 Enter 는 "". */
    Optional<String> ask(String label, InputSource in);

    /** 장면 전환 사이의 짧은 멈춤. 줄 출력에서는 멈추지 않는다. */
    void pause(long millis);

    @Override
    void close();
}
