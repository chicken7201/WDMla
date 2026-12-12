package com.gtnewhorizons.wdmla.impl.ui.component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizons.wdmla.api.accessor.Accessor;
import com.gtnewhorizons.wdmla.api.provider.IComponentProvider;
import com.gtnewhorizons.wdmla.api.ui.IComponent;
import com.gtnewhorizons.wdmla.api.ui.ITooltip;
import com.gtnewhorizons.wdmla.impl.ProviderGuard;

/** Preserves the shared tree so header extensions can still find and replace earlier rows. */
public final class TooltipTransaction {

    private final List<TooltipComponent> panels = new ArrayList<>();
    private final List<List<IComponent>> before = new ArrayList<>();
    private final List<net.minecraft.util.ResourceLocation> tags = new ArrayList<>();

    /** Captures nested rows, including the inline title and icon slots. */
    private void save(TooltipComponent panel) {
        panels.add(panel);
        tags.add(panel.tag);
        before.add(new ArrayList<>(panel.children));
        for (IComponent child : panel.children) {
            if (child instanceof TooltipComponent nested) save(nested);
        }
    }

    /** Restores additions, removals, replacements and clears in every pre-existing panel. */
    private void rollback() {
        for (int i = 0; i < panels.size(); i++) {
            panels.get(i).children = before.get(i);
            panels.get(i).tag = tags.get(i);
        }
    }

    /** Records individual rows of providers with multiple independently selectable fields. */
    public static void mark(ITooltip tooltip, String feature) {
        if (tooltip instanceof TooltipComponent panel && !panel.children.isEmpty()) {
            IComponent last = panel.children.get(panel.children.size() - 1);
            if (last instanceof Component component) component.legacyFeature = feature;
        }
    }

    /** Counts only inserted or replaced components as evidence of native output. */
    private boolean changed(Set<String> features) {
        for (int i = 0; i < panels.size(); i++) {
            List<IComponent> current = panels.get(i).children;
            List<IComponent> old = before.get(i);
            for (int j = old.size(); j < current.size(); j++) {
                if (current.get(j) instanceof Component component && component.legacyFeature != null) {
                    features.add(component.legacyFeature);
                }
            }
            if (current.size() > old.size()) return true;
            for (int j = 0; j < current.size(); j++) {
                if (current.get(j) != old.get(j) && !old.contains(current.get(j))) return true;
            }
        }
        return false;
    }

    /** A title or collecting indicator alone cannot replace inventory or tank contents. */
    static boolean hasContent(String id, Set<String> features) {
        return switch (id) {
            case "universal:item_storage" -> features.contains("storage.items");
            case "universal:fluid_storage" -> features.contains("storage.fluids");
            default -> true;
        };
    }

    /** Records only successfully produced rows for this frame. */
    public static <T extends Accessor> void append(IComponentProvider<T> provider, ITooltip tooltip, T accessor,
            Set<String> rendered) {
        ProviderGuard.CLIENT.call(provider, false, () -> {
            TooltipTransaction transaction = new TooltipTransaction();
            if (tooltip instanceof TooltipComponent root) transaction.save(root);
            boolean committed = false;
            try {
                provider.appendTooltip(tooltip, accessor);
                String id = provider.getUid().toString();
                if (transaction.changed(rendered) && hasContent(id, rendered)) rendered.add(id);
                committed = true;
                return true;
            } finally {
                if (!committed) transaction.rollback();
            }
        });
    }
}
