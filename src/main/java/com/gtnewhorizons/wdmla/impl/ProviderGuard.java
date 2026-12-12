package com.gtnewhorizons.wdmla.impl;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import net.minecraft.nbt.NBTTagCompound;

import org.apache.logging.log4j.LogManager;

/** Separates registered instances and logical sides even on an integrated server. */
public final class ProviderGuard {

    public static final ProviderGuard CLIENT = new ProviderGuard(System::nanoTime);
    public static final ProviderGuard SERVER = new ProviderGuard(System::nanoTime);
    private final Map<Object, Long> failures = new IdentityHashMap<>();
    private final LongSupplier clock;

    /** Uses monotonic time for the retry deadline. */
    ProviderGuard(LongSupplier clock) {
        this.clock = clock;
    }

    @FunctionalInterface
    public interface Call<T> {
        /** Runs a callback, including reflective legacy methods. */
        T invoke() throws Exception;
    }

    /** Expires a suspension without retaining successful instances. */
    private synchronized boolean blocked(Object provider) {
        Long since = failures.get(provider);
        if (since == null) return false;
        if (clock.getAsLong() - since < TimeUnit.SECONDS.toNanos(5)) return true;
        failures.remove(provider);
        return false;
    }

    /** Returns the fallback on mod errors but propagates fatal JVM errors. */
    public <T> T call(Object provider, T fallback, Call<T> action) {
        if (blocked(provider)) return fallback;
        try {
            return action.invoke();
        } catch (VirtualMachineError | ThreadDeath fatal) {
            throw fatal;
        } catch (Throwable failure) {
            synchronized (this) {
                failures.put(provider, clock.getAsLong());
            }
            LogManager.getLogger("WDMla").warn("Suspended provider " + provider.getClass().getName() + " for 5s", failure);
            return fallback;
        }
    }

    @FunctionalInterface
    public interface Writer {
        /** Returns the resulting native or legacy tag. */
        NBTTagCompound write(NBTTagCompound data) throws Exception;
    }

    /** Commits nested edits only after the entire callback succeeds. */
    public void collect(Object provider, NBTTagCompound target, Writer writer) {
        NBTTagCompound result = call(provider, null,
                () -> Objects.requireNonNull(writer.write((NBTTagCompound) target.copy())));
        if (result == null || result == target) return;
        target.func_150296_c().clear();
        for (String key : result.func_150296_c()) target.setTag(key, result.getTag(key));
    }
}
