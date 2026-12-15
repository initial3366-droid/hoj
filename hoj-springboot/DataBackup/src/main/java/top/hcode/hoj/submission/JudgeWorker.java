package top.hcode.hoj.submission;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import top.hcode.hoj.JudgeTrace;
import top.hcode.hoj.pojo.vo.ConfigVO;
import top.hcode.hoj.contract.JudgeProtocol;

import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.*;

@Slf4j(topic = "hoj")
@Component
@ConditionalOnProperty(name="hoj.durable.enabled", havingValue="true")
public class JudgeWorker implements DisposableBean {
    private final JudgeTasks tasks;
    private final RestTemplate http;
    private final ExecutorService workers;
    private final int limit;
    private final Map<Long, JudgeTasks.Job> active = new ConcurrentHashMap<>();
    private final ConfigVO config;
    @Value("${hoj.durable.signal:true}")
    private boolean signal;
    @Value("${hoj.durable.warn-seconds:60}")
    private int warnSeconds;
    @Value("${hoj.static-node:}")
    private String staticNode;
    private int turn;
    private final AtomicBoolean queued = new AtomicBoolean();
    private final ExecutorService dispatcher = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("judge-dispatch").factory());

    public JudgeWorker(JudgeTasks tasks, RestTemplate http, ConfigVO config,
                       @Value("${hoj.durable.workers:8}") int limit) {
        if (limit < 1 || limit > 256) {
            throw new IllegalArgumentException("Invalid durable judge configuration");
        }
        this.tasks = tasks;
        this.http = http;
        this.limit = limit;
        this.config = config;
        workers = Executors.newFixedThreadPool(limit);
    }

    @TransactionalEventListener
    public void onReady(JudgeTasks.Ready event) {
        if (signal) wake();
    }

    // Coalesce notifications; the DB scanner also handles restarts, retries and lost signals.
    @Scheduled(fixedDelayString="${hoj.durable.poll-ms:500}")
    public void wake() {
        if (dispatcher.isShutdown() || !queued.compareAndSet(false,true)) return;
        dispatcher.execute(() -> {
            queued.set(false);
            try {
                poll();
            } catch (RuntimeException e) {
                log.error("Judge dispatch deferred type={}",e.getClass().getSimpleName());
            }
        });
    }

    private void poll() {
        String token = config.getJudgeToken();
        if (token == null || token.isBlank() || "no_judge_token".equals(token)) {
            throw new IllegalStateException("Set a judge token before enabling durable dispatch");
        }
        if (free() <= 0) return;
        // Give ordinary submissions first choice on every fourth pass.
        boolean contestFirst = ++turn % 4 != 0;
        dispatch(contestFirst);
        dispatch(!contestFirst);
    }

    // A single static node cannot accept more than its advertised slot count.
    // No cached capacity across batches. The database still arbitrates v1 and other peers.
    private int free() {
        int available = limit;
        if (!staticNode.isEmpty()) {
            for (JudgeTasks.Job job : active.values()) available = Math.min(available, job.capacity);
        }
        return available - active.size();
    }

    private void dispatch(boolean contest) {
        int free = free();
        if (free <= 0) return;
        for (long id : tasks.due(contest,free)) {
            if (active.containsKey(id)) continue;
            JudgeTasks.Job job = tasks.claim(id);
            if (job == null) break;
            active.put(id,job);
            workers.execute(() -> execute(job));
            if (free() <= 0) break;
        }
    }

    private void execute(JudgeTasks.Job job) {
        long id = job.request.submitId;
        long start = System.nanoTime();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(JudgeTrace.HEADER,job.trace);
            headers.set(JudgeProtocol.TOKEN,config.getJudgeToken());
            JudgeProtocol.Result response = http.postForObject("http://" + job.url + JudgeProtocol.PATH,
                    new HttpEntity<>(job.request,headers),JudgeProtocol.Result.class);
            if (response == null) throw new IllegalStateException("Empty judge response");
            JudgeTrace.record(job.trace,id,"http",start,200);
            tasks.settle(id,job,response,null);
        } catch (RuntimeException e) {
            String reason = e.getClass().getSimpleName();
            log.warn("Judge attempt failed submit={} type={}",id,reason);
            JudgeTrace.record(job.trace,id,"attempt_error",start,reason);
            try {
                tasks.settle(id,job,null,reason);
            } catch (RuntimeException failure) {
                log.error("Deferred to lease recovery submit={} type={}",id,failure.getClass().getSimpleName());
            }
        } finally {
            active.remove(id,job);
            if (signal) wake();
        }
    }

    @Scheduled(fixedDelayString="${hoj.durable.health-ms:30000}")
    public void checkHealth() {
        tasks.checkHealth(Math.max(1, warnSeconds));
    }

    @Scheduled(fixedDelay=15000)
    public void recover() {
        for (JudgeTasks.Job job : active.values()) tasks.renew(job);
        for (long id : tasks.expired()) {
            try {
                tasks.settle(id,null,null,"LeaseExpired");
            } catch (RuntimeException e) {
                log.error("Lease recovery failed submit={} type={}",id,e.getClass().getSimpleName());
            }
        }
    }

    @Override
    public void destroy() {
        dispatcher.shutdownNow();
        workers.shutdownNow();
    }
}
