package app.plataforma.security;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Limitador de janela fixa em memoria, por chave. Adequado para UMA instancia (Fase 0).
 * Com varias instancias, migrar para Redis (ver BACKLOG F-10b).
 */
public final class FixedWindowRateLimiter {
    private static final int MAX_KEYS = 10_000;

    private static final class Window {
        final long start;
        int count;

        Window(long start) {
            this.start = start;
        }
    }

    private final int limit;
    private final long windowMillis;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(int limit, long windowMillis) {
        this(limit, windowMillis, System::currentTimeMillis);
    }

    public FixedWindowRateLimiter(int limit, long windowMillis, LongSupplier clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public boolean tryAcquire(String key) {
        long now = clock.getAsLong();
        int[] observed = new int[1];
        windows.compute(key, (k, old) -> {
            Window w = old;
            if (w == null || now - w.start >= windowMillis) {
                w = new Window(now);
            }
            w.count++;
            observed[0] = w.count;
            return w;
        });
        if (windows.size() > MAX_KEYS) {
            windows.entrySet().removeIf(e -> now - e.getValue().start >= windowMillis);
        }
        return observed[0] <= limit;
    }
}
