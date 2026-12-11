package mcp.mobius.waila.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.gtnewhorizons.wdmla.api.Mods;
import com.gtnewhorizons.wdmla.impl.ui.drawable.BreakProgressDrawable;
import com.gtnewhorizons.wdmla.wailacompat.ModernRendererAdapter;
import com.gtnewhorizons.wdmla.wailacompat.parser.AspectArgsParser;
import com.gtnewhorizons.wdmla.wailacompat.parser.EnergyArgsParser;
import com.gtnewhorizons.wdmla.wailacompat.parser.FluidArgsParser;
import com.gtnewhorizons.wdmla.wailacompat.parser.HealthArgsParser;
import com.gtnewhorizons.wdmla.wailacompat.parser.ProgressArgsParser;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import mcp.mobius.waila.api.impl.DataAccessorCommon;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import mcp.mobius.waila.handlers.VanillaTooltipHandler;
import mcp.mobius.waila.handlers.nei.NEIHandler;
import mcp.mobius.waila.overlay.tooltiprenderers.TTRenderBar;
import mcp.mobius.waila.overlay.tooltiprenderers.TTRenderStack;
import mcp.mobius.waila.server.ProxyServer;

/**
 * Waila client proxy.
 * 
 * @see com.gtnewhorizons.wdmla.ClientProxy
 */
public class ProxyClient extends ProxyServer {

    /** Creates the Waila-compatible client proxy. */
    public ProxyClient() {}

    /** Registers client tooltip handlers, renderers, and lifecycle event listeners. */
    @Override
    public void registerHandlers() {

        if (Mods.NOTENOUGHITEMS.isLoaded()) {
            NEIHandler.register();
        } else {
            MinecraftForge.EVENT_BUS.register(new VanillaTooltipHandler());
        }

        ModuleRegistrar.instance().addConfig("General", "general.showents");
        ModuleRegistrar.instance().addConfig("General", "general.showhp");
        ModuleRegistrar.instance().addConfig("General", "general.showcrop");
        ModuleRegistrar.instance()
                .registerTooltipRenderer("waila.health", new ModernRendererAdapter(new HealthArgsParser()));
        ModuleRegistrar.instance().registerTooltipRenderer("waila.stack", new TTRenderStack());
        ModuleRegistrar.instance()
                .registerTooltipRenderer("waila.progress", new ModernRendererAdapter(new ProgressArgsParser()));
        ModuleRegistrar.instance()
                .registerTooltipRenderer("waila.fluid", new ModernRendererAdapter(new FluidArgsParser()));
        ModuleRegistrar.instance()
                .registerTooltipRenderer("waila.rfenergy", new ModernRendererAdapter(new EnergyArgsParser()));
        ModuleRegistrar.instance()
                .registerTooltipRenderer("waila.tcaspect", new ModernRendererAdapter(new AspectArgsParser()));
        ModuleRegistrar.instance().registerTooltipRenderer("waila.bar", new TTRenderBar());

        MinecraftForge.EVENT_BUS.register(new WorldUnloadEventHandler());
        MinecraftForge.EVENT_BUS.register(new BlockBreakEventHandler());
    }

    /** Returns the optional legacy custom font object. */
    @Override
    public Object getFont() {
        return null;
    }

    public static class WorldUnloadEventHandler {

        /** Resets the shared legacy accessor when the client world unloads. */
        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload event) {
            if (!event.world.isRemote) return;
            DataAccessorCommon.instance = new DataAccessorCommon();
            mcp.mobius.waila.api.impl.DataAccessorFMP.instance.reset();
            com.gtnewhorizons.wdmla.overlay.RayTracing.instance().clear();
            com.gtnewhorizons.wdmla.wailacompat.ChromaticTooltipsBridge.clear();
        }
    }

    public static class BlockBreakEventHandler {

        /** Records a local non-instant block break for the WDMla break-progress overlay. */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onBlockBreak(BlockEvent.BreakEvent event) {
            if (event.getPlayer().equals(Minecraft.getMinecraft().thePlayer)
                    && event.block.getBlockHardness(event.world, event.x, event.y, event.z) != 0.0f) {
                BreakProgressDrawable.INSTANCE.isBlockBrokenRecently = true;
            }
        }
    }
}
