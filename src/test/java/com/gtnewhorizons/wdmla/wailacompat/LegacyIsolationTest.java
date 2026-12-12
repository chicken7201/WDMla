package com.gtnewhorizons.wdmla.wailacompat;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import net.minecraft.util.StatCollector;

import org.junit.jupiter.api.Test;

import com.gtnewhorizons.wdmla.config.General;

import mcp.mobius.waila.api.impl.TipList;

class LegacyIsolationTest {

    /** Confirms a legacy provider cannot leak changed text or tag sets after throwing. */
    @Test
    void restoresTaggedRowsAndContinues() {
        TipList<String, String> rows = new TipList<>();
        rows.add("first", "tag");
        Object broken = new Object();
        List<String> unchanged = DataProviderCompat.apply(broken, rows, copy -> {
            ((TipList<String, String>) copy).removeTag("first", "tag");
            copy.clear();
            copy.add("bad");
            throw new RuntimeException();
        });
        assertSame(rows, unchanged);
        assertTrue(rows.getTags("first").contains("tag"));
        assertSame(rows, DataProviderCompat.apply(broken, rows, copy -> Collections.emptyList()));
        List<String> result = DataProviderCompat.apply(new Object(), rows, copy -> {
            copy.add("later");
            return copy;
        });
        assertEquals(2, result.size());
        assertEquals("later", result.get(1));
        assertTrue(((TipList<String, String>) result).getTags(0).contains("tag"));
    }

    /** Keeps renderer-token ownership across subsequent legacy callbacks. */
    @Test
    void retainsOriginalRowOwners() {
        Object first = new Object();
        Object next = new Object();
        List<String> rows = DataProviderCompat.apply(first, Collections.emptyList(), copy -> {
            copy.add("one");
            return copy;
        });
        DataProviderCompat.ProviderRows result = (DataProviderCompat.ProviderRows) DataProviderCompat.apply(next, rows, copy -> {
            copy.add("two");
            return copy;
        });
        assertSame(first, result.sources.get("one"));
        assertSame(next, result.sources.get("two"));
    }

    /** Keeps unrelated rows, earlier providers and explicitly disabled replacement settings. */
    @Test
    void handlesMixedAddonRows() {
        boolean override = General.overrideWailaTooltips;
        boolean legacy = General.forceLegacy;
        try {
            String provider = "net.darkhax.wawla.addons.generic.AddonGenericTiles";
            String light = StatCollector.translateToLocal("tooltip.wawla.lightLevel") + ": 12";
            List<String> rows = new ArrayList<>(Arrays.asList(light, light, "hardness"));
            General.overrideWailaTooltips = false;
            General.forceLegacy = false;
            LegacyOverlap.filter(provider, 1, rows, Collections.singleton("core:light_level"));
            assertEquals(3, rows.size());
            General.overrideWailaTooltips = true;
            LegacyOverlap.filter(provider, 1, rows, Collections.emptySet());
            assertEquals(3, rows.size());
            LegacyOverlap.filter(provider, 1, rows, Collections.singleton("core:light_level"));
            assertEquals(Arrays.asList(light, "hardness"), rows);
        } finally {
            General.overrideWailaTooltips = override;
            General.forceLegacy = legacy;
        }
    }

    /** Requires evidence from the matching provider in the current frame. */
    @Test
    void preservesLegacyFallback() {
        String harvest = "squeek.wailaharvestability.WailaHandler";
        String horse = "net.darkhax.wawla.addons.vanillamc.AddonVanillaEntities";
        String fluid = "tterrag.wailaplugins.plugins.PluginIFluidHandler";
        Set<String> shown = Collections.singleton("harvestability:modern");
        assertFalse(LegacyOverlap.replaced(harvest, "tool", Collections.emptySet()));
        assertTrue(LegacyOverlap.replaced(harvest, "tool", shown));
        assertFalse(LegacyOverlap.replaced(horse, "speed", shown));
        String speed = StatCollector.translateToLocal("tooltip.wawla.speed") + ": 12";
        assertTrue(LegacyOverlap.replaced(horse, speed, Collections.singleton("minecraft:horse")));
        assertFalse(LegacyOverlap.replaced(horse, "extra", Collections.singleton("minecraft:horse")));
        assertFalse(LegacyOverlap.replaced(fluid, "waila.fluid", shown));
        assertTrue(LegacyOverlap.replaced(fluid, "waila.fluid", Collections.singleton("universal:fluid_storage")));
        assertFalse(LegacyOverlap.replaced(fluid, "extra", Collections.singleton("universal:fluid_storage")));
        assertFalse(LegacyOverlap.replaced("unrelated", "tool", shown));
    }
}
