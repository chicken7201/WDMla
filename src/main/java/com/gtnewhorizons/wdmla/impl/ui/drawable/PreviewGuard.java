package com.gtnewhorizons.wdmla.impl.ui.drawable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import org.apache.logging.log4j.LogManager;

/** Render-thread cache with no references to world, tile or entity instances. */
final class PreviewGuard {
    static final PreviewGuard BLOCKS = new PreviewGuard(System::nanoTime);
    static final PreviewGuard ENTITIES = new PreviewGuard(System::nanoTime);

    private final Map<Object, Long> failed = new LinkedHashMap<>();
    private final LongSupplier clock;
    private boolean drawing;

    /** Injects a monotonic clock so retries can be tested without a GL context. */
    PreviewGuard(LongSupplier clock) {
        this.clock = clock;
    }

    /** Runs a model in isolation, switching to a flat sprite while its renderer is suspended. */
    void draw(Object key, Runnable model, Runnable sprite) {
        if (drawing) return;
        drawing = true;
        try {
            Long since = failed.get(key);
            if (since == null || clock.getAsLong() - since >= TimeUnit.SECONDS.toNanos(30)) {
                failed.remove(key);
                try {
                    model.run();
                    return;
                } catch (VirtualMachineError | ThreadDeath fatal) {
                    throw fatal;
                } catch (Throwable failure) {
                    if (failed.size() >= 256) failed.remove(failed.keySet().iterator().next());
                    failed.put(key, clock.getAsLong());
                    LogManager.getLogger("WDMla").warn("Using a flat icon for " + key, failure);
                }
            }
            try {
                sprite.run();
            } catch (VirtualMachineError | ThreadDeath fatal) {
                throw fatal;
            } catch (Throwable ignored) {
                // A missing atlas or broken icon must not abort the remaining HUD.
            }
        } finally {
            drawing = false;
        }
    }
}
