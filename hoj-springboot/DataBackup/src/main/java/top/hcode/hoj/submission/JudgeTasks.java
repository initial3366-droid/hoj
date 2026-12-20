package top.hcode.hoj.submission;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import top.hcode.hoj.JudgeTrace;
import top.hcode.hoj.contract.JudgeProtocol;
import top.hcode.hoj.judge.ChooseUtils;
import top.hcode.hoj.pojo.entity.judge.JudgeServer;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** MySQL is authoritative. Mutations lock the submission, task and node in that order. */
@Slf4j(topic = "hoj")
@Service
@RequiredArgsConstructor
public class JudgeTasks {
    private final JdbcTemplate db;
    private final ChooseUtils nodes;
    private final RankRevision ranks;
    private final ApplicationEventPublisher events;

    public record Ready(long submitId) {}

    @Value("${hoj.durable.enabled:false}")
    private boolean enabled;
    @Value("${hoj.durable.accept:true}")
    private boolean accept;
    @Value("${hoj.durable.contests:false}")
    private boolean contests;

    public boolean accepts(boolean contest) {
        return enabled && accept && (!contest || contests);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(long id) {
        Map<String,Object> judge = db.queryForMap(
                "SELECT version,cid,status FROM judge WHERE submit_id=? FOR UPDATE", id);
        int version = number(judge,"version");
        if (number(judge,"status") != 5) throw new IllegalStateException("Submission is not pending");
        long cid = ((Number)judge.get("cid")).longValue();
        String trace = JudgeTrace.id(null);
        // Insert before any locking read on judge_task. Two absent keys can share
        // the same InnoDB gap and deadlock when both transactions then insert.
        db.update("INSERT INTO judge_task(submit_id,generation,contest,trace_id) VALUES(?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE submit_id=submit_id", id,version,cid != 0,trace);
        Map<String,Object> row = lockTask(id).get(0);
        if (!trace.equals(row.get("trace_id"))) {
            if (number(row,"generation") >= version) return;
            release(row);
            db.update("UPDATE judge_task SET generation=?,trace_id=?,contest=?,state='READY',attempt=0," +
                    "lease_id=NULL,node_id=NULL,lease_until=NULL,error_type=NULL,next_run_at=NOW(3) WHERE submit_id=?",
                    version,trace,cid != 0,id);
        }
        ranks.bump(cid);
        events.publishEvent(new Ready(id));
        JudgeTrace.event(trace,id,"persist",0,cid == 0 ? "general" : "contest");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean revoke(long id) {
        if (!enabled) return false;
        List<Map<String,Object>> tasks = lockTask(id);
        if (tasks.isEmpty()) return false;
        Map<String,Object> old = tasks.get(0);
        release(old);
        db.update("UPDATE judge_task SET state='CANCELLED',lease_id=NULL,node_id=NULL,lease_until=NULL WHERE submit_id=?",id);
        return true;
    }

    private List<Map<String,Object>> lockTask(long id) {
        return db.queryForList("SELECT *, lease_until > NOW(3) AS valid FROM judge_task WHERE submit_id=? FOR UPDATE",id);
    }

    private static int number(Map<String,Object> row, String key) {
        return ((Number)row.get(key)).intValue();
    }

    private void release(Map<String,Object> task) {
        if (task.get("node_id") != null) {
            db.update("UPDATE judge_server SET task_number=GREATEST(0,task_number-1) WHERE id=?",task.get("node_id"));
        }
    }

    public List<Long> due(boolean contest, int limit) {
        return db.queryForList("SELECT submit_id FROM judge_task WHERE state='READY' AND contest=? " +
                "AND next_run_at<=NOW(3) ORDER BY next_run_at,submit_id LIMIT ?",Long.class,contest,limit);
    }

    // v1 work can also reserve slots, so a surplus over the v2 count alone is legitimate.
    public void checkHealth(int warnSeconds) {
        var health = db.queryForMap("""
                SELECT
                  (SELECT COUNT(*) FROM judge_task WHERE state='READY'
                     AND next_run_at <= TIMESTAMPADD(SECOND, -?, NOW(3))) AS overdue_count,
                  (SELECT COUNT(*) FROM judge_server s LEFT JOIN
                     (SELECT node_id, COUNT(*) n FROM judge_task WHERE state='RUNNING' GROUP BY node_id) r
                     ON r.node_id=s.id
                   WHERE s.task_number < COALESCE(r.n,0) OR s.task_number > s.max_task_number) AS drift
                """, warnSeconds);
        if (number(health, "overdue_count") > 0 || number(health, "drift") > 0) {
            log.warn("judge_health delayed={} inconsistent_nodes={} threshold_seconds={}",
                    health.get("overdue_count"), health.get("drift"), warnSeconds);
        }
    }

    public List<Long> expired() {
        return db.queryForList("SELECT submit_id FROM judge_task WHERE state='RUNNING' AND lease_until<=NOW(3) " +
                "ORDER BY lease_until LIMIT 32",Long.class);
    }

    public static class Job {
        public final JudgeProtocol.Request request = new JudgeProtocol.Request();
        public String url;
        public String trace;
        public int capacity;
    }

    @Transactional
    public Job claim(long id) {
        List<Map<String,Object>> rows = db.queryForList("SELECT version,status,pid,language,code,uid,cid FROM judge WHERE submit_id=? FOR UPDATE",id);
        List<Map<String,Object>> tasks = db.queryForList("SELECT *, TIMESTAMPDIFF(MICROSECOND,next_run_at,NOW(3)) DIV 1000 AS delay_ms FROM judge_task " +
                "WHERE submit_id=? AND state='READY' AND next_run_at<=NOW(3) FOR UPDATE",id);
        if (tasks.isEmpty()) return null;
        Map<String,Object> task = tasks.get(0);
        if (rows.isEmpty() || number(rows.get(0),"status") != 5 ||
                number(rows.get(0),"version") != number(task,"generation")) {
            revoke(id);
            return null;
        }
        JudgeServer node = nodes.chooseServer(false);
        if (node == null) return null;
        Map<String,Object> source = rows.get(0);
        Job job = new Job();
        job.url = node.getUrl();
        job.capacity = node.getMaxTaskNumber();
        job.trace = (String)task.get("trace_id");
        job.request.submitId = id;
        job.request.generation = number(task,"generation");
        job.request.leaseId = JudgeTrace.id(null);
        job.request.problemId = ((Number)source.get("pid")).longValue();
        job.request.language = (String)source.get("language");
        job.request.code = (String)source.get("code");
        // Rejudges and recovered attempts must always build a fresh executable.
        if (job.request.generation == 0 && number(task, "attempt") == 0) {
            job.request.compilerScope = cn.hutool.crypto.SecureUtil.sha256(source.get("uid") + ":" + source.get("cid"));
        }
        db.update("UPDATE judge_task SET state='RUNNING',attempt=attempt+1,node_id=?,lease_id=?, " +
                "lease_until=NOW(3)+INTERVAL 90 SECOND WHERE submit_id=?",node.getId(),job.request.leaseId,id);
        db.update("UPDATE judge SET status=6,judger=? WHERE submit_id=?",node.getName(),id);
        JudgeTrace.event(job.trace,id,"ready",((Number)task.get("delay_ms")).longValue(),number(task,"attempt")+1);
        return job;
    }

    public boolean renew(Job job) {
        return db.update("UPDATE judge_task SET lease_until=NOW(3)+INTERVAL 90 SECOND WHERE submit_id=? " +
                "AND state='RUNNING' AND lease_id=? AND lease_until>NOW(3)",job.request.submitId,job.request.leaseId)==1;
    }

    // A null job is reserved for the expired-lease scanner. An expired worker cannot settle its own lease.
    @Transactional
    public void settle(long id, Job job, JudgeProtocol.Result result, String error) {
        List<Map<String,Object>> rows = db.queryForList("SELECT version,status,cid,uid,pid,gid FROM judge WHERE submit_id=? FOR UPDATE",id);
        List<Map<String,Object>> tasks = lockTask(id);
        if (tasks.isEmpty()) return;
        Map<String,Object> task = tasks.get(0);
        if (!"RUNNING".equals(task.get("state"))) return;
        boolean valid = number(task,"valid") == 1;
        if (job == null ? valid : !valid || !job.request.leaseId.equals(task.get("lease_id"))) return;
        int version = number(task,"generation");
        if (rows.isEmpty() || version != number(rows.get(0),"version") || number(rows.get(0),"status") != 6) {
            revoke(id);
            return;
        }
        if (result != null && (result.submitId != id || result.generation != version ||
                !Objects.equals(result.leaseId,task.get("lease_id")) || result.status == null ||
                result.cases == null || !java.util.Arrays.asList(-3,-2,-1,0,1,2,3,4,8,10).contains(result.status))) {
            throw new IllegalArgumentException("Invalid judge response");
        }
        release(task);
        int attempt = number(task,"attempt");
        if (job == null || (result == null && attempt >= 3)) {
            AfterCommit.run(() -> log.warn("judge_health submit={} generation={} attempt={} reason={} exhausted={}",
                    id, version, attempt, error, attempt >= 3));
        }
        if (result == null && attempt < 3) {
            db.update("UPDATE judge SET status=5,judger=NULL WHERE submit_id=?",id);
            db.update("UPDATE judge_task SET state='READY',node_id=NULL,lease_id=NULL,lease_until=NULL," +
                    "next_run_at=TIMESTAMPADD(SECOND,?,NOW(3)),error_type=? WHERE submit_id=?",attempt*2,error,id);
            return;
        }
        boolean failed = result == null;
        if (failed) {
            result = new JudgeProtocol.Result();
            result.status = 10;
            result.errorMessage = "Judge unavailable after retries. Please resubmit.";
        }
        long start = System.nanoTime();
        saveResult(id, rows.get(0), result);
        db.update("UPDATE judge_task SET state=?,node_id=NULL,lease_id=NULL,lease_until=NULL,error_type=? WHERE submit_id=?",
                failed ? "FAILED" : "DONE", error, id);
        JudgeTrace.record((String)task.get("trace_id"),id,"write",start,result.status);
    }

    private void saveResult(long id, Map<String,Object> judge, JudgeProtocol.Result result) {
        db.update("UPDATE judge SET status=?,score=?,heuristic_score=?,oi_rank_score=?,time=?,memory=?,error_message=? WHERE submit_id=?",
                result.status,result.score,result.heuristicScore,result.oiRankScore,result.time,result.memory,result.errorMessage,id);
        db.update("DELETE FROM judge_case WHERE submit_id=?",id);
        if (!result.cases.isEmpty()) {
            db.batchUpdate("INSERT INTO judge_case(submit_id,uid,pid,case_id,status,time,memory,score,heuristic_score,group_num,seq,mode," +
                    "input_data,output_data,user_output) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", result.cases, 100, (ps,c) -> {
                Object[] fields = {id,judge.get("uid"),judge.get("pid"),c.caseId,c.status,c.time,c.memory,c.score,c.heuristicScore,
                        c.groupNum,c.seq,c.mode,c.inputData,c.outputData,c.userOutput};
                for (int i=0;i<fields.length;i++) ps.setObject(i+1,fields[i]);
            });
        }
        long cid = ((Number)judge.get("cid")).longValue();
        if (cid != 0) {
            int record = result.status == 0 ? 1 : java.util.Arrays.asList(-3,-1,1,2,3).contains(result.status) ? -1 : 0;
            int changed = db.update("UPDATE contest_record SET status=?,score=?,use_time=? WHERE cid=? AND submit_id=?",
                    record,result.score,result.time,cid,id);
            if (changed != 1) throw new IllegalStateException("Expected one contest record");
            ranks.bump(cid);
        } else if (judge.get("gid") == null) {
            db.update("DELETE FROM user_acproblem WHERE submit_id=?",id);
            if (result.status == 0) {
                db.update("INSERT INTO user_acproblem(uid,pid,submit_id) VALUES(?,?,?)",judge.get("uid"),judge.get("pid"),id);
            }
        }
    }
}
