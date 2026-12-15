package top.hcode.hoj;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** One ID per local dispatch, including rejudges. Never log request bodies. */
public final class JudgeTrace {
    public static final String HEADER = "X-HOJ-Judge-Trace";
    public static final String KEY = "judgeTrace";
    private static final Logger LOG = LoggerFactory.getLogger("hoj");

    private JudgeTrace() {}

    public static String id(String value) {
        return value != null && value.matches("[0-9a-f]{32}")
                ? value : UUID.randomUUID().toString().replace("-", "");
    }

    public static void stage(Long submitId, String stage, long start, Object outcome) {
        record(MDC.get(KEY), submitId, stage, start, outcome);
    }

    public static void record(String trace, Long submitId, String stage, long start, Object outcome) {
        event(trace, submitId, stage, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), outcome);
    }

    public static void event(String trace, Long submitId, String stage, long ms, Object outcome) {
        LOG.info("judge_trace id={} submit={} stage={} ms={} outcome={}", trace, submitId, stage, ms, outcome);
    }
}
