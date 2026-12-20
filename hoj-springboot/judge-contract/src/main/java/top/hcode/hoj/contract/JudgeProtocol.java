package top.hcode.hoj.contract;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** The v2 wire format deliberately excludes credentials, user profiles and persistence models. */
public final class JudgeProtocol {
    private JudgeProtocol() {}

    public static final String PATH = "/v2/judge";
    public static final String TOKEN = "X-HOJ-Judge-Token";

    public static class Request {
        public long submitId;
        public int generation;
        public String leaseId;
        public long problemId;
        public String language;
        public String code;
        public String compilerScope;
    }

    public static class Result {
        public long submitId;
        public int generation;
        public String leaseId;
        public Integer status;
        public Integer time;
        public Integer memory;
        public Integer score;
        public BigDecimal heuristicScore;
        public Integer oiRankScore;
        public String errorMessage;
        public List<Case> cases = new ArrayList<>();
    }

    public static class Case {
        public Long caseId;
        public Integer status;
        public Integer time;
        public Integer memory;
        public Integer score;
        public BigDecimal heuristicScore;
        public Integer groupNum;
        public Integer seq;
        public String mode;
        public String inputData;
        public String outputData;
        public String userOutput;
    }
}
