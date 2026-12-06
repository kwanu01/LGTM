package core;

import ai.AttitudeState;
import ai.Directive;
import ai.MoveType;
import java.util.List;
import model.ClueMark;

/** 한 턴의 결과 묶음. tell 은 이번 턴 뒤에 흘릴 관찰 신호(없으면 null). */
public record TurnResult(MoveType move, String line, AttitudeState before, AttitudeState state,
                         List<ClueMark> newClues, Directive directive, String tell,
                         boolean interviewEnded, String endReason) {
    public boolean stateChanged() { return before != state; }
}
