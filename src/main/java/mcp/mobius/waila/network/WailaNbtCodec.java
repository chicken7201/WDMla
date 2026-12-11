package mcp.mobius.waila.network;

import java.io.IOException;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;

import io.netty.buffer.ByteBuf;

/** Waila 1.19.29+ NBT framing, with support for reading older servers' short frames. */
public final class WailaNbtCodec {

    /** Prevents construction of the stateless codec. */
    private WailaNbtCodec() {}

    /** Writes the modern 32-bit compressed length, allowing NBT larger than 32767 bytes. */
    public static void write(ByteBuf target, NBTTagCompound tag) throws IOException {
        if (tag == null) {
            target.writeInt(-1);
            return;
        }
        byte[] compressed = CompressedStreamTools.compress(tag);
        target.writeInt(compressed.length);
        target.writeBytes(compressed);
    }

    /** Reads one NBT record and rejects invalid lengths before allocating memory. */
    public static NBTTagCompound read(ByteBuf source) throws IOException {
        int remaining = source.readableBytes();
        if (remaining < 2) throw new IOException("Truncated Waila NBT length");
        int start = source.readerIndex();
        // Prefer a valid modern length while accepting the old short prefix from legacy responses.
        boolean modern = remaining >= 4 && (source.getInt(start) == -1
                || (source.getInt(start) >= 0 && source.getInt(start) <= remaining - 4));
        int length = modern ? source.readInt() : source.readShort();
        if (length == -1 && (modern || remaining == 2)) return null;
        if (length < 0 || length > source.readableBytes()) throw new IOException("Invalid Waila NBT length: " + length);
        byte[] compressed = new byte[length];
        source.readBytes(compressed);
        return CompressedStreamTools.func_152457_a(compressed, NBTSizeTracker.field_152451_a);
    }
}
