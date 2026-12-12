package com.gtnewhorizons.wdmla.wailacompat;

import java.util.List;
import java.util.Set;

import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.gtnewhorizons.wdmla.config.General;

/** Filters known addon output for this target, never unregistering an addon or touching its NBT. */
final class LegacyOverlap {
    private static final String WP = "tterrag.wailaplugins.plugins.Plugin";
    private static final String WAWLA = "net.darkhax.wawla.addons.";

    /** Prevents construction of the row matcher. */
    private LegacyOverlap() {}

    /** Restricts filtering to the body segment produced by this provider. */
    static void filter(String name, int start, List<String> rows, Set<String> rendered) {
        if (!General.overrideWailaTooltips || General.forceLegacy || rendered.isEmpty() || start >= rows.size()) return;
        if (!name.startsWith(WAWLA) && !name.startsWith(WP) && !name.equals("squeek.wailaharvestability.WailaHandler")) return;
        for (int index = rows.size() - 1; index >= start; index--) {
            String row = EnumChatFormatting.getTextWithoutFormattingCodes(rows.get(index));
            if (replaced(name, row, rendered)) rows.remove(index);
        }
    }

    /** Matches single-purpose callbacks or individual labels for callbacks with mixed information. */
    static boolean replaced(String name, String row, Set<String> shown) {
        return switch (name) {
            case "squeek.wailaharvestability.WailaHandler" -> shown.contains("harvestability:modern");
            case WP + "IFluidHandler" -> shown.contains("universal:fluid_storage") && row.contains("waila.fluid");
            case WP + "IC2Crops" -> shown.contains("ic2:crop_details");
            case WP + "Harvestcraft" -> shown.contains("harvestcraft:fruit_growth_rate");
            case WP + "Forestry" -> shown.contains("forestry:wailaplugins_details")
                    && ((shown.contains("ForestryEnergy") && row.matches("[0-9]+ / [0-9]+ RF"))
                    || matchesPlugin(row, shown, "ForestryHeat", "engineHeat")
                    || matchesPlugin(row, shown, "ForestryPollinated", "pollinated")
                    || matchesPlugin(row, shown, "ForestryBreedProgress", "breedProgress")
                    || matchesPlugin(row, shown, "ForestryJubilant", "isJubilant", "isNotJubilant")
                    || matchesPlugin(row, shown, "ForestryQueen", "mainbee")
                    || matchesPlugin(row, shown, "ForestryDrone", "secondarybee")
                    || matchesPlugin(row, shown, "ForestryProduction", "effectiveProductionMul"));
            case WP + "Railcraft" ->
                    (shown.contains("railcraft:wailaplugins_details")
                    || shown.contains("railcraft:wailaplugins_locomotive"))
                    && (matchesPlugin(row, shown, "RailcraftFormed", "formed")
                    || matchesPlugin(row, shown, "RailcraftEnergy", "energyStored", "generating")
                    || matchesPlugin(row, shown, "RailcraftHeat", "engineTemp")
                    || matchesPlugin(row, shown, "RailcraftCharge", "charge")
                    || matchesPlugin(row, shown, "RailcraftWaterRate", "currentRate",
                            "biomeHumidityRate", "rainingRate", "snowingRate", "cantSeeTheSkyRate"));
            case WAWLA + "vanillamc.AddonVanillaEntities" -> shown.contains("minecraft:horse") && label(row, "jumpStrength", "speed")
                    || shown.contains("minecraft:primed_tnt") && label(row, "tnt.fuse")
                    || (shown.contains("minecraft:villager_profession") || shown.contains("minecraft:witch_profession"))
                            && label(row, "profession")
                    || shown.contains("universal:item_storage") && label(row, "item");
            case WAWLA + "vanillamc.AddonVanillaTiles" ->
                    shown.contains("minecraft:furnace") && label(row, "input", "output", "fuel")
                    || shown.contains("minecraft:beacon") && marked(row, shown, "levels", "primary", "secondary")
                    || shown.contains("minecraft:player_head_header") && label(row, "owner");
            case WAWLA + "generic.AddonGenericEntities" -> shown.contains("core:armor") && label(row, "armor")
                    || shown.contains("core:equipment") && label(row, "heldItem", "feet", "leggings", "chestplate", "helmet")
                    || shown.contains("minecraft:animal") && label(row, "age", "birth")
                    || shown.contains("wdmla:pet_sit") && label(row, "sit")
                    || shown.contains("wdmla:pet_owner") && label(row, "owner");
            case WAWLA + "generic.AddonGenericTiles" ->
                    shown.contains("harvestability:modern") && label(row, "canHarvest", "blockLevel", "toolType")
                    || shown.contains("core:light_level") && label(row, "lightLevel")
                    || shown.contains("core:break_progress_text") && label(row, "progress")
                    || shown.contains("minecraft:bed") && label(row, "sleepable");
            case WAWLA + "thaumcraft.AddonThaumcraftTiles" ->
                    shown.contains("thaumcraft:wawla_details")
                    && (marked(row, shown, "thaumcraft.aspect", "amount", "thaumcraft.linked",
                            "thaumcraft.dimension", "thaumcraft.experience", "item")
                    || shown.contains("wand") && !row.contains(": ") && !row.contains(" | ")
                    || shown.contains("wandCharge") && row.contains(" | "));
            case WAWLA + "tinkersconstruct.AddonTinkersTiles" ->
                    shown.contains("tconstruct:wawla_details")
                    && (marked(row, shown, "item", "tinkers.dryness", "fuel")
                    || shown.contains("slabItems") && label(row, "input", "output"));
            case WAWLA + "jewelrycraft.AddonJewelrycraftTiles" ->
                    shown.contains("jewelrycraft:wawla_details")
                    && marked(row, shown, "jewelry.molten", "jewelry.unmelted", "jewelry.melttime", "jewelry.cooling");
            case WAWLA + "pixelmon.AddonPixelmonEntities" -> shown.contains("pixelmon:wawla_entity_details")
                    && (label(row, "pixelmon.nature", "pixelmon.ability", "pixelmon.size", "pixelmon.happiness")
                    || shown.contains("pixelmon.helditem") && label(row, "pixelmon.helditem")
                    || shown.contains("pixelmon.iv") && row.startsWith("IV's - Atk:")
                    || shown.contains("pixelmon.ev") && row.startsWith("EV's - Atk:"));
            case WAWLA + "pixelmon.AddonPixelmonTiles" -> shown.contains("pixelmon:wawla_apricorn")
                    && label(row, "pixelmon.growth", "pixelmon.product");
            default -> false;
        };
    }

    /** Matches the localized portion before a WAILAPlugins format placeholder. */
    private static boolean matchesPlugin(String row, Set<String> shown, String feature, String... keys) {
        if (!shown.contains(feature)) return false;
        for (String key : keys) {
            String format = StatCollector.translateToLocal("wp.hud.msg." + key);
            int end = format.indexOf('%');
            if (end > 0 ? row.startsWith(format.substring(0, end)) : row.equals(format)) return true;
        }
        return false;
    }

    /** Requires a marker on the actual component for each independent WAWLA value. */
    private static boolean marked(String row, Set<String> shown, String... keys) {
        for (String key : keys) {
            if (shown.contains(key) && label(row, key)) return true;
        }
        return false;
    }

    /** Resolves WAWLA's translated label rather than comparing English strings. */
    private static boolean label(String row, String... keys) {
        for (String key : keys) {
            if (row.startsWith(StatCollector.translateToLocal("tooltip.wawla." + key) + ": ")) return true;
        }
        return false;
    }
}
