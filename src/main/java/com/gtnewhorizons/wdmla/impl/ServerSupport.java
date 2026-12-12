package com.gtnewhorizons.wdmla.impl;

import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

/** Negotiates through the existing FML mod list without changing Waila packet formats. */
public final class ServerSupport {
    private static volatile boolean legacyOnly;
    private static final String[] LEGACY = { "WailaX", "WailaY", "WailaZ" };
    private static final String[] NATIVE = { "x", "y", "z" };

    /** Prevents construction of the connection state holder. */
    private ServerSupport() {}

    /** Keeps unknown and older WDMla servers on the original request path. */
    public static void observe(Map<String, String> mods) {
        legacyOnly = mods.containsKey("Waila") && !mods.containsKey("wdmla");
    }

    /** Enables native requests only if the handshake did not identify a plain Waila server. */
    public static boolean nativeRequests() {
        return !legacyOnly;
    }

    /** Validates either coordinate convention without treating missing coordinates as zero. */
    public static boolean matchesBlock(NBTTagCompound tag, int x, int y, int z) {
        String[] keys = tag.hasKey("WailaX") ? LEGACY : NATIVE;
        return tag.hasKey(keys[0], 99) && tag.hasKey(keys[1], 99) && tag.hasKey(keys[2], 99)
                && tag.getInteger(keys[0]) == x && tag.getInteger(keys[1]) == y && tag.getInteger(keys[2]) == z;
    }

    /** Accepts the legacy entity identifier and native identifier. */
    public static boolean matchesEntity(NBTTagCompound tag, int id) {
        String key = tag.hasKey("WailaEntityID") ? "WailaEntityID" : "EntityId";
        return tag.hasKey(key, 99) && tag.getInteger(key) == id;
    }
}
