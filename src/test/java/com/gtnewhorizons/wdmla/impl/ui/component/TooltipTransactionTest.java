package com.gtnewhorizons.wdmla.impl.ui.component;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.util.ResourceLocation;

import org.junit.jupiter.api.Test;

import com.gtnewhorizons.wdmla.api.accessor.Accessor;
import com.gtnewhorizons.wdmla.api.provider.IComponentProvider;
import com.gtnewhorizons.wdmla.api.ui.ITooltip;

class TooltipTransactionTest {
    /** Provides a headless panel without loading Minecraft's font or textures. */
    private static TooltipComponent panel() {
        return new TooltipComponent(new ArrayList<>(), null, null, null);
    }

    /** Wraps a synthetic provider in the production transaction. */
    private static void append(ITooltip root, Set<String> evidence, Consumer<ITooltip> action) {
        TooltipTransaction.append(new IComponentProvider<Accessor>() {
            /** Identifies this test output. */
            @Override
            public ResourceLocation getUid() {
                return new ResourceLocation("test", "rows");
            }

            /** Exercises the requested tree mutations. */
            @Override
            public void appendTooltip(ITooltip tooltip, Accessor accessor) {
                action.accept(tooltip);
            }
        }, root, null, evidence);
    }

    /** Keeps storage fallbacks for titles, collecting messages and empty groups. */
    @Test
    void requiresMatchingStorageRows() {
        Set<String> features = new HashSet<>();
        assertFalse(TooltipTransaction.hasContent("universal:item_storage", features));
        features.add("storage.fluids");
        assertFalse(TooltipTransaction.hasContent("universal:item_storage", features));
        assertTrue(TooltipTransaction.hasContent("universal:fluid_storage", features));
        features.add("storage.items");
        assertTrue(TooltipTransaction.hasContent("universal:item_storage", features));
    }

    /** A failed callback may clear and replace nested rows as well as append new ones. */
    @Test
    void restoresNestedChangesAndRecordsOnlyOutput() {
        Set<String> evidence = new HashSet<>();
        TooltipComponent root = panel();
        TooltipComponent title = panel();
        ResourceLocation key = new ResourceLocation("test", "title");
        root.child(title.tag(key));
        title.child(panel());
        append(root, evidence, tooltip -> {
            title.clear();
            tooltip.replaceChildWithTag(key, panel());
            tooltip.child(panel());
            throw new IllegalStateException();
        });
        assertEquals(1, root.childrenSize());
        assertSame(title, root.getChildWithTag(key));
        assertEquals(1, title.childrenSize());
        append(root, evidence, tooltip -> {});
        assertTrue(evidence.isEmpty());
        append(root, evidence, tooltip -> title.child(panel()));
        assertTrue(evidence.contains("test:rows"));
    }
}
