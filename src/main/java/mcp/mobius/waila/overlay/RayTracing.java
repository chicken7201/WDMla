package mcp.mobius.waila.overlay;

/** Shares WDMla's target with legacy addons instead of running a second ray tracer. */
@Deprecated
public class RayTracing {

    private static final RayTracing INSTANCE = new RayTracing();

    /** Creates the legacy facade without creating another target state. */
    private RayTracing() {}

    /** Returns the facade used by legacy Waila addons. */
    public static RayTracing instance() {
        return INSTANCE;
    }

    /** Returns the current target from the native ray tracer. */
    public net.minecraft.util.MovingObjectPosition getTarget() {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().getTarget();
    }

    /** Updates the native target. */
    public void fire() {
        com.gtnewhorizons.wdmla.overlay.RayTracing.instance().fire();
    }

    /** Clears the shared target. */
    public void clear() {
        com.gtnewhorizons.wdmla.overlay.RayTracing.instance().clear();
    }

    /** Returns the block stack for the shared target. */
    public net.minecraft.item.ItemStack getTargetStack() {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().getTargetStack();
    }

    /** Returns the entity for the shared target. */
    public net.minecraft.entity.Entity getTargetEntity() {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().getTargetEntity();
    }

    /** Resolves the shared target's item form. */
    public net.minecraft.item.ItemStack getIdentifierStack() {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().getIdentifierStack();
    }

    /** Resolves the shared target's entity form. */
    public net.minecraft.entity.Entity getIdentifierEntity() {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().getIdentifierEntity();
    }

    /** Resolves candidate item forms for the shared target. */
    public java.util.ArrayList<net.minecraft.item.ItemStack> getIdentifierItems() {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().getIdentifierItems();
    }

    /** Performs a legacy ray trace using native liquid settings. */
    public net.minecraft.util.MovingObjectPosition rayTrace(net.minecraft.entity.EntityLivingBase entity,
            double distance, float partialTicks) {
        return com.gtnewhorizons.wdmla.overlay.RayTracing.instance().rayTrace(entity, distance, partialTicks);
    }
}
