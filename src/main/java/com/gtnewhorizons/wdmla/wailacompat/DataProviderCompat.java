package com.gtnewhorizons.wdmla.wailacompat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;

import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import com.gtnewhorizons.wdmla.api.Identifiers;
import com.gtnewhorizons.wdmla.impl.ProviderGuard;

import mcp.mobius.waila.api.ITaggedList;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaEntityProvider;
import mcp.mobius.waila.api.impl.ConfigHandler;
import mcp.mobius.waila.api.impl.DataAccessorCommon;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import mcp.mobius.waila.api.impl.TipList;
import mcp.mobius.waila.cbcore.LangUtil;
import mcp.mobius.waila.client.KeyEvent;
import mcp.mobius.waila.utils.WailaExceptionHandler;

/**
 * Gathers all tooltips from Waila modules by mimicking legacy api call.
 */
public class DataProviderCompat {

    /** Collects legacy block tooltip lines while removing item rows already represented by the native summary. */
    public List<String> getLegacyBlockTooltips(ItemStack itemForm, DataAccessorCommon legacyAccessor,
            boolean nativeItemStorageRendered) {
        return getLegacyBlockTooltips(itemForm, legacyAccessor,
                nativeItemStorageRendered ? java.util.Collections.singleton(Identifiers.ITEM_STORAGE.toString())
                        : java.util.Collections.emptySet());
    }

    /** Applies only replacements observed during this frame. */
    public List<String> getLegacyBlockTooltips(ItemStack itemForm, DataAccessorCommon legacyAccessor, Set<String> rendered) {
        List<String> legacyTooltips = new TipList<String, String>();
        Object previousTarget = LegacyFluidRenderer.setRenderedTarget(
                rendered.contains(Identifiers.FLUID_STORAGE.toString()) ? legacyAccessor.getTileEntity() : null);
        try {
            // some WailaHead Handlers modify item name text, so we have to insert dummy item name to avoid crash
            HUDHandlerCompat.getBlocksWailaHead(itemForm, legacyTooltips, legacyAccessor);
            LinkedHashMap<Integer, List<IWailaDataProvider>> legacyHeadProviders = new LinkedHashMap<>();
            legacyHeadProviders.putAll(ModuleRegistrar.instance().getHeadProviders(legacyAccessor.getBlock()));
            legacyHeadProviders.putAll(ModuleRegistrar.instance().getHeadProviders(legacyAccessor.getTileEntity()));
            for (List<IWailaDataProvider> providersList : legacyHeadProviders.values()) {
                for (IWailaDataProvider dataProvider : providersList) {
                    legacyTooltips = apply(dataProvider, legacyTooltips,
                            rows -> dataProvider.getWailaHead(itemForm, rows, legacyAccessor, ConfigHandler.instance()));
                }
            }
            if (!legacyTooltips.isEmpty()) {
                legacyTooltips.remove(0);
            }

            LinkedHashMap<Integer, List<IWailaDataProvider>> legacyBodyProviders = new LinkedHashMap<>();
            legacyBodyProviders.putAll(ModuleRegistrar.instance().getBodyProviders(legacyAccessor.getBlock()));
            legacyBodyProviders.putAll(ModuleRegistrar.instance().getBodyProviders(legacyAccessor.getTileEntity()));
            IWailaConfigHandler config = ConfigHandler.instance();
            boolean hasAdvancedBodyAvailable = false;
            boolean isAdvancedKeyDown = KeyEvent.key_show_advanced.getIsKeyPressed();
            for (List<IWailaDataProvider> providersList : legacyBodyProviders.values()) {
                for (IWailaDataProvider dataProvider : providersList) {
                    List<String> original = legacyTooltips;
                    boolean[] advanced = { false };
                    legacyTooltips = apply(dataProvider, legacyTooltips, rows -> {
                        int start = rows.size();
                        rows = dataProvider.getWailaBody(itemForm, rows, legacyAccessor, config);
                        filter(dataProvider, legacyAccessor, legacyAccessor.getTileEntity(), start, rows, rendered);
                        LegacyGregTechTooltipCompat.filterBody(dataProvider, start, rows);
                        advanced[0] = dataProvider.hasWailaAdvancedBody(itemForm, legacyAccessor, config);
                        if (advanced[0] && isAdvancedKeyDown) {
                            start = rows.size();
                            rows = dataProvider.getWailaAdvancedBody(itemForm, rows, legacyAccessor, config);
                            filter(dataProvider, legacyAccessor, legacyAccessor.getTileEntity(), start, rows, rendered);
                        }
                        return rows;
                    });
                    hasAdvancedBodyAvailable |= legacyTooltips != original && advanced[0];
                }
            }
            if (hasAdvancedBodyAvailable && !isAdvancedKeyDown) {
                String keyName = GameSettings.getKeyDisplayString(KeyEvent.key_show_advanced.getKeyCode());
                legacyTooltips.add(LangUtil.translateG("hud.msg.holdkeymoreinfo", keyName));
            }

            // Hopefully no mod edits mod name in Waila...
            LinkedHashMap<Integer, List<IWailaDataProvider>> legacyTailProviders = new LinkedHashMap<>();
            legacyTailProviders.putAll(ModuleRegistrar.instance().getTailProviders(legacyAccessor.getBlock()));
            legacyTailProviders.putAll(ModuleRegistrar.instance().getTailProviders(legacyAccessor.getTileEntity()));
            for (List<IWailaDataProvider> providersList : legacyTailProviders.values()) {
                for (IWailaDataProvider dataProvider : providersList) {
                    legacyTooltips = apply(dataProvider, legacyTooltips,
                            rows -> dataProvider.getWailaTail(itemForm, rows, legacyAccessor, ConfigHandler.instance()));
                }
            }
            LegacyFluidStorageCompat.filterEmptyFluidRows(legacyAccessor, legacyTooltips);
        } catch (Exception e) {
            WailaExceptionHandler.handleErr(e, this.getClass().toString(), legacyTooltips);
        } finally {
            LegacyFluidRenderer.setRenderedTarget(previousTarget);
        }

        return legacyTooltips;
    }

    /** Collects legacy entity tooltip lines from registered Waila providers. */
    public List<String> getLegacyEntityTooltips(Entity entity, DataAccessorCommon legacyAccessor) {
        return getLegacyEntityTooltips(entity, legacyAccessor, java.util.Collections.emptySet());
    }

    /** Filters entity rows using successful native outputs. */
    public List<String> getLegacyEntityTooltips(Entity entity, DataAccessorCommon legacyAccessor, Set<String> rendered) {
        List<String> legacyTooltips = new TipList<String, String>();
        try {
            // some WailaHead Handlers modify item name text, so we have to insert dummy item name to avoid crash
            HUDHandlerCompat.getEntitiesWailaHead(entity, legacyTooltips);
            for (List<IWailaEntityProvider> providersList : ModuleRegistrar.instance()
                    .getHeadEntityProviders(legacyAccessor.getEntity()).values()) {
                for (IWailaEntityProvider dataProvider : providersList) {
                    legacyTooltips = apply(dataProvider, legacyTooltips,
                            rows -> dataProvider.getWailaHead(entity, rows, legacyAccessor, ConfigHandler.instance()));
                }
            }
            if (!legacyTooltips.isEmpty()) {
                legacyTooltips.remove(0);
            }

            for (List<IWailaEntityProvider> providersList : ModuleRegistrar.instance()
                    .getBodyEntityProviders(legacyAccessor.getEntity()).values()) {
                for (IWailaEntityProvider dataProvider : providersList) {
                    legacyTooltips = apply(dataProvider, legacyTooltips, rows -> {
                        int start = rows.size();
                        rows = dataProvider.getWailaBody(entity, rows, legacyAccessor, ConfigHandler.instance());
                        filter(dataProvider, legacyAccessor, entity, start, rows, rendered);
                        return rows;
                    });
                }
            }

            // Hopefully no mod edits mod name in Waila...
            for (List<IWailaEntityProvider> providersList : ModuleRegistrar.instance()
                    .getTailEntityProviders(legacyAccessor.getEntity()).values()) {
                for (IWailaEntityProvider dataProvider : providersList) {
                    legacyTooltips = apply(dataProvider, legacyTooltips,
                            rows -> dataProvider.getWailaTail(entity, rows, legacyAccessor, ConfigHandler.instance()));
                }
            }
            LegacyFluidStorageCompat.filterEmptyFluidRows(legacyAccessor, legacyTooltips);
        } catch (Exception e) {
            WailaExceptionHandler.handleErr(e, this.getClass().toString(), legacyTooltips);
        }

        return legacyTooltips;
    }

    /** Retains the source of legacy renderer tokens until their deferred conversion. */
    static final class ProviderRows extends TipList<String, String> {
        final java.util.IdentityHashMap<String, Object> sources = new java.util.IdentityHashMap<>();
    }

    /** Stages tagged rows so failed edits cannot erase another provider's work. */
    static List<String> apply(Object provider, List<String> original, UnaryOperator<List<String>> callback) {
        return ProviderGuard.CLIENT.call(provider, original, () -> {
            ProviderRows staged = copy(original);
            List<String> result = Objects.requireNonNull(callback.apply(staged));
            ProviderRows committed = result == staged ? staged : copy(result);
            for (String row : committed) {
                Objects.requireNonNull(row);
                Object source = original instanceof ProviderRows prior ? prior.sources.get(row) : null;
                committed.sources.put(row, source == null ? provider : source);
            }
            return committed;
        });
    }

    /** Copies the tag sets as well as the visible text for legacy ITaggedList consumers. */
    private static ProviderRows copy(List<String> source) {
        ProviderRows rows = new ProviderRows();
        for (String line : source) {
            Objects.requireNonNull(line);
            if (source instanceof ITaggedList) {
                Set<String> tags = ((ITaggedList<String, String>) source).getTags(line);
                if (tags == null || tags.isEmpty()) rows.add(line);
                else rows.add(line, tags);
            } else {
                rows.add(line);
            }
        }
        return rows;
    }

    /** Scopes replacement to the current callback and the actual native output. */
    private static void filter(Object provider, DataAccessorCommon accessor, Object target, int start,
            List<String> rows, Set<String> rendered) {
        if (provider instanceof IWailaDataProvider block) {
            LegacyItemStorageCompat.filterBody(block, accessor, start, rows,
                    rendered.contains(Identifiers.ITEM_STORAGE.toString()));
        }
        if (rendered.contains(Identifiers.FLUID_STORAGE.toString())) {
            LegacyFluidStorageCompat.filterBody(provider, target, start, rows);
        }
        LegacyOverlap.filter(provider.getClass().getName(), start, rows, rendered);
    }
}
