package com.gtnewhorizons.wdmla.impl.ui.drawable;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class PreviewGuardTest {
    /** Simulates a TESR error and a failing sprite, then verifies independent keys and retry. */
    @Test
    void fallsBackAndRecovers() {
        AtomicLong time = new AtomicLong();
        PreviewGuard guard = new PreviewGuard(time::get);
        StringBuilder calls = new StringBuilder();
        Runnable bad = () -> {
            calls.append("3");
            throw new LinkageError();
        };
        Runnable sprite = () -> calls.append("2");
        guard.draw("a", bad, sprite);
        guard.draw("a", bad, sprite);
        guard.draw("b", () -> calls.append("b"), sprite);
        assertEquals("322b", calls.toString());
        guard.draw("a", bad, () -> { throw new IllegalStateException(); });
        time.set(TimeUnit.SECONDS.toNanos(30));
        guard.draw("a", () -> calls.append("ok"), sprite);
        assertEquals("322bok", calls.toString());
    }
}
