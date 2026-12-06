package io;

import core.Round;
import core.Selection;

/** 일상 배경(MUNDANE)의 90일 성과 보고서: 점장·대표가 쓴 메모체. */
public final class PerformanceReportRenderer extends ReportRenderer {
    @Override
    public String heading(Round round) { return "══ 90일 성과 보고서 " + "═".repeat(46); }

    @Override
    protected String header(Round r, Selection s) {
        return "작성  " + r.scenario().writer() + "\n"
            + rule() + "\n"
            + "채용  " + hiredName(s) + (s.refused() ? "  (입사 거절)" : "") + "\n"
            + rule() + "\n";
    }

    @Override
    protected String hireeBlock(Round r, Selection s) {
        var b = new StringBuilder(" [1] 채용자 근무 기록\n");
        for (var l : hireEvents(s)) b.append(event(l)).append('\n');
        return b.toString();
    }

    @Override
    protected String gradeBlock(Selection s) {
        return " [4] 종합 등급  " + s.grade() + "   \"" + comment(s) + "\"\n"
            + "     " + basis(s) + "\n"
            + "     " + MATCH_NOTE + "\n";
    }
}
