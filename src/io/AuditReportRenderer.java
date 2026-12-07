package io;

import core.Round;
import core.Selection;
import model.Lang;

/** 기밀 배경(SECRET)의 사후 감사 보고서: 문서번호·열람 등급이 붙은 공문체. */
public final class AuditReportRenderer extends ReportRenderer {
    @Override
    public String heading(Round round) {
        return Lang.en() ? "══ Classified post-hire audit D+90 " + "═".repeat(35) : "══ 기밀 사후 감사 보고서 D+90 " + "═".repeat(40);
    }

    @Override
    protected String header(Round r, Selection s) {
        if (Lang.en())
            return "Doc " + r.documentNo() + "      Clearance " + r.clearance() + "      Do not distribute\n"
                + rule() + "\n"
                + "Hired  " + hiredName(s) + (s.refused() ? "  (offer declined)" : "") + "      On the interviewer's judgment\n"
                + rule() + "\n";
        return "문서 " + r.documentNo() + "      열람 등급 " + r.clearance() + "      배포 금지\n"
            + rule() + "\n"
            + "채용  " + hiredName(s) + (s.refused() ? "  (채용 거절)" : "") + "      면접관 귀하의 판단\n"
            + rule() + "\n";
    }

    @Override
    protected String hireeBlock(Round r, Selection s) {
        var b = new StringBuilder(Lang.t(" [1] 채용자 관찰 기록\n", " [1] Observation log: new hire\n"));
        for (var l : hireEvents(s)) b.append(event(l)).append('\n');
        return b.toString();
    }

    @Override
    protected String gradeBlock(Selection s) {
        return Lang.t(" [4] 종합 등급  ", " [4] Overall grade  ") + s.grade() + "   \"" + comment(s) + "\"\n"
            + Lang.t("     판정 근거  ", "     Basis  ") + basis(s) + "\n"
            + "     " + matchNote() + "\n";
    }
}
