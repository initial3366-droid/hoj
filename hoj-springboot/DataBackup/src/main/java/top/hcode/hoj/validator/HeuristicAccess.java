package top.hcode.hoj.validator;

import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import top.hcode.hoj.pojo.entity.problem.Problem;

public final class HeuristicAccess {
    private HeuristicAccess() {}

    public static boolean isAdmin() {
        Subject user = SecurityUtils.getSubject();
        return user.hasRole("root") || user.hasRole("admin") || user.hasRole("problem_admin");
    }

    public static boolean canView(Problem problem, long now) {
        if (!Boolean.TRUE.equals(problem.getIsHeuristic())) return true;
        return (problem.getAuth() == 1
                && (problem.getHeuristicStartTime() == null || now >= problem.getHeuristicStartTime().getTime())
                && (problem.getHeuristicEndTime() == null || now < problem.getHeuristicEndTime().getTime()))
                || isAdmin();
    }
}
