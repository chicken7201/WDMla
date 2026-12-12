package com.gtnewhorizons.wdmla.plugin.ae2;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class AE2StorageSummaryProviderTest {
    /** A plain Waila reply lacks the local cell counts, while an empty drive has an explicit zero. */
    @Test
    void requiresBothCounts() {
        NBTTagCompound data = new NBTTagCompound();
        assertFalse(AE2StorageSummaryProvider.hasCellCounts(data));
        data.setInteger("AE2Slots", 10);
        assertFalse(AE2StorageSummaryProvider.hasCellCounts(data));
        data.setString("AE2Installed", "unknown");
        assertFalse(AE2StorageSummaryProvider.hasCellCounts(data));
        data.setInteger("AE2Installed", 0);
        assertTrue(AE2StorageSummaryProvider.hasCellCounts(data));
    }
}
