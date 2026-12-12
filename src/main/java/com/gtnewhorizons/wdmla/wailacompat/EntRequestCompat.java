package com.gtnewhorizons.wdmla.wailacompat;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

import com.gtnewhorizons.wdmla.impl.ProviderGuard;

import cpw.mods.fml.common.network.NetworkRegistry;
import io.netty.channel.ChannelHandlerContext;
import mcp.mobius.waila.api.IWailaEntityProvider;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import mcp.mobius.waila.network.Message0x03EntRequest;
import mcp.mobius.waila.utils.AccessHelper;
import mcp.mobius.waila.utils.WailaExceptionHandler;

/**
 * Handles entity data request from client, calls all necessary providers
 */
public class EntRequestCompat {

    public static void handleRequest(ChannelHandlerContext ctx, NBTTagCompound tag, Message0x03EntRequest msg) {
        World world = DimensionManager.getWorld(msg.dim);
        if (world == null) return;
        Entity entity = world.getEntityByID(msg.id);
        if (entity == null) return;
        try {
            EntityPlayerMP player = ((NetHandlerPlayServer) ctx.channel().attr(NetworkRegistry.NET_HANDLER)
                    .get()).playerEntity;

            if (ModuleRegistrar.instance().hasNBTEntityProviders(entity)) {
                for (List<IWailaEntityProvider> providersList : ModuleRegistrar.instance().getNBTEntityProviders(entity)
                        .values()) {
                    for (IWailaEntityProvider provider : providersList) {
                        ProviderGuard.SERVER.collect(provider, tag, data -> {
                            try {
                                return provider.getNBTData(player, entity, data, world);
                            } catch (AbstractMethodError | NoSuchMethodError missing) {
                                return AccessHelper.getNBTData(provider, entity, (NBTTagCompound) tag.copy());
                            }
                        });
                    }
                }

            } else {
                NBTTagCompound snapshot = (NBTTagCompound) tag.copy();
                entity.writeToNBT(snapshot);
                for (String key : snapshot.func_150296_c()) tag.setTag(key, snapshot.getTag(key));
            }

            tag.setInteger("WailaEntityID", entity.getEntityId());
        } catch (Exception e) {
            WailaExceptionHandler.handleErr(e, entity.getClass().toString(), null);
        }
    }
}
