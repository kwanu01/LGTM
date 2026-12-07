package io;

import core.Round;
import core.Selection;
import model.Lang;

/** 일상 배경(MUNDANE)의 90일 성과 보고서: 점장·대표가 쓴 메모체. */
public final class PerformanceReportRenderer extends ReportRenderer {
    @Override
    public String heading(Round round) {
        return Lang.en() ? "══ 90-day performance report " + "═".repeat(37) : "══ 90일 성과 보고서 " + "═".repeat(46);
    }

    @Override
    protected String header(Round r, Selection s) {
        if (Lang.en())
            return "From  " + r.scenario().writer() + "\n"
                + rule() + "\n"
                + "Hired  " + hiredName(s) + (s.refused() ? "  (declined the offer)" : "") + "\n"
                + rule() + "\n";
        return "작성  " + r.scenario().writer() + "\n"
            + rule() + "\n"
            + "채용  " + hiredName(s) + (s.refused() ? "  (입사 거절)" : "") + "\n"
            + rule() + "\n";
    }

    @Override
    protected String hireeBlock(Round r, Selection s) {
        var b = new StringBuilder(Lang.t(" [1] 채용자 근무 기록\n", " [1] New hire's work record\n"));
        for (var l : hireEvents(s)) b.append(event(l)).append('\n');
        return b.toString();
    }

    @Override
    protected String gradeBlock(Selection s) {
        return Lang.t(" [4] 종합 등급  ", " [4] Overall grade  ") + s.grade() + "   \"" + comment(s) + "\"\n"
            + "     " + basis(s) + "\n"
            + "     " + matchNote() + "\n";
    }
}
