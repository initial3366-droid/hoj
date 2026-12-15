package top.hcode.hoj.utils;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Join overlapping reads only. No stored results, permission checks or writes belong here. */
public final class InFlightRead<K,V> {
    private final ConcurrentHashMap<K, CompletableFuture<V>> active = new ConcurrentHashMap<>();

    public V run(K key, Supplier<V> read) {
        var pending = new CompletableFuture<V>();
        var previous = active.putIfAbsent(key, pending);
        if (previous != null) return previous.join();
        try {
            V result = read.get();
            pending.complete(result);
            return result;
        } catch (Throwable error) {
            pending.completeExceptionally(error);
            throw error;
        } finally {
            active.remove(key, pending);
        }
    }
}
