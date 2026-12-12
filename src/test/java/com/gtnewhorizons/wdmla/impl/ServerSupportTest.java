package com.gtnewhorizons.wdmla.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class ServerSupportTest {

    /** Distinguishes a plain Waila peer from older WDMla and unknown handshakes. */
    @Test
    void separatesPeers() {
        try {
            ServerSupport.observe(Collections.singletonMap("Waila", "1.20.2"));
            assertFalse(ServerSupport.nativeRequests());
            ServerSupport.observe(Collections.singletonMap("wdmla", "old"));
            assertTrue(ServerSupport.nativeRequests());
        } finally {
            ServerSupport.observe(Collections.emptyMap());
        }
        assertTrue(ServerSupport.nativeRequests());
    }

    /** Missing IDs never identify the origin or entity zero. */
    @Test
    void checksBothPacketConventions() {
        NBTTagCompound tag = new NBTTagCompound();
        assertFalse(ServerSupport.matchesBlock(tag, 0, 0, 0));
        assertFalse(ServerSupport.matchesEntity(tag, 0));
        tag.setInteger("x", 1);
        tag.setInteger("y", 0);
        tag.setInteger("z", -3);
        assertTrue(ServerSupport.matchesBlock(tag, 1, 0, -3));
        tag.setInteger("WailaX", 5);
        assertFalse(ServerSupport.matchesBlock(tag, 5, 0, 0));
        tag.setInteger("WailaY", 0);
        tag.setInteger("WailaZ", 0);
        assertTrue(ServerSupport.matchesBlock(tag, 5, 0, 0));
        assertFalse(ServerSupport.matchesBlock(tag, 1, 0, -3));
        tag.setInteger("EntityId", 9);
        assertTrue(ServerSupport.matchesEntity(tag, 9));
        tag.setInteger("WailaEntityID", 4);
        assertTrue(ServerSupport.matchesEntity(tag, 4));
        assertFalse(ServerSupport.matchesEntity(tag, 9));
    }
}
