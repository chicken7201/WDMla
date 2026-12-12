package com.gtnewhorizons.wdmla.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class ProviderGuardTest {

    /** Separates equal instances and both logical sides until the retry deadline. */
    @Test
    void retriesOnlyFailingInstance() {
        AtomicLong time = new AtomicLong();
        ProviderGuard client = new ProviderGuard(time::get);
        ProviderGuard server = new ProviderGuard(time::get);
        Object bad = new String("same");
        Object good = new String("same");
        assertFalse(client.call(bad, false, () -> { throw new NoSuchMethodError(); }));
        assertTrue(client.call(good, false, () -> true));
        assertTrue(server.call(bad, false, () -> true));
        time.set(TimeUnit.SECONDS.toNanos(5) - 1);
        assertFalse(client.call(bad, false, () -> true));
        time.incrementAndGet();
        assertTrue(client.call(bad, false, () -> true));
        assertThrows(OutOfMemoryError.class, () -> client.call(good, false, () -> { throw new OutOfMemoryError(); }));
    }

    /** Exercises nested tag mutation, deletion and replacement without touching a real world. */
    @Test
    void commitsOnlySuccessfulWrites() {
        ProviderGuard guard = new ProviderGuard(System::nanoTime);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("nested", new NBTTagCompound());
        root.setInteger("old", 7);
        guard.collect(new Object(), root, data -> {
            data.getCompoundTag("nested").setInteger("bad", 1);
            data.removeTag("old");
            data.setInteger("leak", 1);
            throw new IllegalArgumentException();
        });
        assertFalse(root.getCompoundTag("nested").hasKey("bad"));
        assertFalse(root.hasKey("leak"));
        assertEquals(7, root.getInteger("old"));
        guard.collect(new Object(), root, data -> {
            NBTTagCompound replacement = (NBTTagCompound) data.copy();
            replacement.setInteger("ok", 3);
            return replacement;
        });
        assertEquals(3, root.getInteger("ok"));
        assertEquals(7, root.getInteger("old"));
    }
}
