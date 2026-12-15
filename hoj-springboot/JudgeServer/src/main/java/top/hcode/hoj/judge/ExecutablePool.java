package top.hcode.hoj.judge;

import cn.hutool.crypto.SecureUtil;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;

import top.hcode.hoj.common.exception.CompileError;
import top.hcode.hoj.common.exception.SubmitError;
import top.hcode.hoj.common.exception.SystemError;
import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Share only the sandbox copy-in source. Every single test still runs in its own sandbox. */
@Component
final class ExecutablePool {
    private static final long TTL = TimeUnit.SECONDS.toNanos(30);
    private final LinkedHashMap<Key, Slot> cache = new LinkedHashMap<>(16, .75f, true);

    @Value("${hoj.compile.reuse:false}")
    private boolean enabled;

    record Key(String owner, long pid, String revision, String compiler, String sourceDigest) {}
    private static final class Slot {
        final Key key;
        final CompletableFuture<String> file = new CompletableFuture<>();
        final long created = System.nanoTime();
        int users;
        Slot(Key key) { this.key = key; }
        boolean expired() { return System.nanoTime() - created > TTL; }
    }

    record Lease(String file, Slot slot, boolean reused) {}

    @FunctionalInterface
    interface Build {
        String compile() throws SystemError, CompileError, SubmitError;
    }

    Key key(String owner, Judge judge, Problem problem, LanguageConfig config) {
        if (!enabled || owner == null || owner.isBlank() || problem.getUserExtraFile() != null
                || !"default".equals(problem.getJudgeMode()) || Boolean.TRUE.equals(problem.getIsFileIO())
                || config.getCompileCommand() == null) return null;
        String code = judge.getCode();
        boolean preprocessed = "main.c".equals(config.getSrcName()) || "main.cpp".equals(config.getSrcName());
        if (preprocessed && (code.contains("__") || code.contains("##") || code.contains("%:") || code.contains("??")
                || code.contains("\\\n") || code.contains("\\\r"))) return null;
        return new Key(owner, problem.getId(), problem.getCaseVersion(), config.toString(), SecureUtil.sha256(code));
    }

    Lease acquire(Key key, Build build) throws SystemError, CompileError, SubmitError {
        if (key == null) return new Lease(build.compile(), null, false);
        Slot slot;
        boolean leader;
        String obsolete = null;
        synchronized (cache) {
            slot = cache.get(key);
            if (slot != null && slot.expired()) {
                cache.remove(key);
                if (slot.users == 0) obsolete = slot.file.join();
                slot = null;
            }
            leader = slot == null;
            if (leader) {
                if (cache.size() >= 16) {
                    Slot oldest = cache.values().iterator().next();
                    cache.remove(oldest.key);
                    if (oldest.users == 0) obsolete = oldest.file.join();
                }
                slot = new Slot(key);
                cache.put(key, slot);
            }
            slot.users++;
        }
        // Never wait for a compiler or a sandbox HTTP request under the cache lock.
        boolean leased = false;
        try {
            if (obsolete != null) SandboxRun.delFile(obsolete);
            if (leader) {
                String file = build.compile();
                if (!SandboxRun.reusable(file)) return new Lease(file, null, false);
                slot.file.complete(file);
                leased = true;
                return new Lease(file, slot, false);
            }
            String file = slot.file.join();
            if (file != null && SandboxRun.fileExists(file)) {
                leased = true;
                return new Lease(file, slot, true);
            }
        } finally {
            if (!leased) {
                // A failed build must wake every waiter. Never share failures or verdicts.
                if (leader) slot.file.complete(null);
                drop(slot, false);
            }
        }
        return new Lease(build.compile(), null, false);
    }

    void release(Lease lease, boolean completed) {
        if (lease == null) return;
        if (lease.slot == null) SandboxRun.delFile(lease.file);
        else drop(lease.slot, completed);
    }

    private void drop(Slot slot, boolean completed) {
        synchronized (cache) {
            if (!completed || slot.expired()) cache.remove(slot.key, slot);
            if (--slot.users != 0 || cache.get(slot.key) == slot) return;
        }
        String file = slot.file.join();
        if (file != null) SandboxRun.delFile(file);
    }

    @Scheduled(fixedDelay = 5000)
    void expire() { purge(false); }

    @PreDestroy
    void close() { purge(true); }

    private void purge(boolean all) {
        List<String> obsolete = new ArrayList<>();
        synchronized (cache) {
            cache.values().removeIf(slot -> {
                if (!all && !slot.expired()) return false;
                if (slot.users == 0) obsolete.add(slot.file.join());
                return true;
            });
        }
        obsolete.forEach(SandboxRun::delFile);
    }
}
