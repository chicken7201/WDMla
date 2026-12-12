package com.gtnewhorizons.wdmla.plugin.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.gtnewhorizons.wdmla.config.PluginsConfig.Core.fancyRendererMode;

class DefaultBlockInfoProviderTest {
    /** Recipe stack overrides win in ALL mode while ordinary blocks retain their configured policy. */
    @Test
    void prioritizesStackOverrides() {
        assertFalse(DefaultBlockInfoProvider.useModel(true, true, fancyRendererMode.ALL));
        assertTrue(DefaultBlockInfoProvider.useModel(false, true, fancyRendererMode.ALL));
        assertFalse(DefaultBlockInfoProvider.useModel(false, true, fancyRendererMode.FALLBACK));
        assertTrue(DefaultBlockInfoProvider.useModel(false, false, fancyRendererMode.FALLBACK));
        assertFalse(DefaultBlockInfoProvider.useModel(false, false, fancyRendererMode.NONE));
    }
}
