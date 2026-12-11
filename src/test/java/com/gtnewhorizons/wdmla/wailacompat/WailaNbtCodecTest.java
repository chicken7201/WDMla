package com.gtnewhorizons.wdmla.wailacompat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Random;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import mcp.mobius.waila.network.WailaNbtCodec;

class WailaNbtCodecTest {

    /** Exercises the former signed-short overflow with incompressible NBT over 64 KiB. */
    @Test
    void roundTripsLargeModernPayload() throws Exception {
        byte[] bytes = new byte[100000];
        new Random(885).nextBytes(bytes);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByteArray("payload", bytes);
        ByteBuf buffer = Unpooled.buffer();
        try {
            WailaNbtCodec.write(buffer, tag);
            assertTrue(buffer.getInt(0) > 65535);
            assertEquals(tag, WailaNbtCodec.read(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    /** Reads the exact short framing sent by Waila 1.9.5 and older WDMla servers. */
    @Test
    void readsLegacyResponse() throws Exception {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", 123);
        byte[] compressed = CompressedStreamTools.compress(tag);
        ByteBuf buffer = Unpooled.buffer();
        try {
            buffer.writeShort(compressed.length);
            buffer.writeBytes(compressed);
            assertEquals(tag, WailaNbtCodec.read(buffer));
        } finally {
            buffer.release();
        }
    }

    /** Preserves the public codec's ability to consume one record from a larger stream. */
    @Test
    void preservesTrailingRecords() throws Exception {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("name", "Waila");
        ByteBuf buffer = Unpooled.buffer();
        try {
            WailaNbtCodec.write(buffer, tag);
            WailaNbtCodec.write(buffer, null);
            buffer.writeInt(885);
            assertEquals(tag, WailaNbtCodec.read(buffer));
            assertNull(WailaNbtCodec.read(buffer));
            assertEquals(885, buffer.readInt());
        } finally {
            buffer.release();
        }
    }

    /** Accepts both versions' null sentinels and rejects truncated or oversized frames. */
    @Test
    void validatesFraming() throws Exception {
        ByteBuf buffer = Unpooled.buffer();
        try {
            WailaNbtCodec.write(buffer, null);
            assertEquals(4, buffer.readableBytes());
            assertNull(WailaNbtCodec.read(buffer));
            buffer.clear().writeShort(-1);
            assertNull(WailaNbtCodec.read(buffer));
            buffer.clear().writeInt(Integer.MAX_VALUE);
            assertThrows(IOException.class, () -> WailaNbtCodec.read(buffer));
            buffer.clear().writeByte(0);
            assertThrows(IOException.class, () -> WailaNbtCodec.read(buffer));
            buffer.clear().writeInt(20).writeByte(0);
            assertThrows(IOException.class, () -> WailaNbtCodec.read(buffer));
        } finally {
            buffer.release();
        }
    }
}
