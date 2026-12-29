package dev.thor;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ThorMod.ID, value = Dist.CLIENT)
public class ClientEvents {
    static final KeyMapping LIGHTNING = new KeyMapping("key.thor.lightning", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G, "key.categories.thor");
    private static boolean flying, jumpWas;
    private static int tapTimer;
    private static boolean rotated;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) { flying = false; return; }
        while (LIGHTNING.consumeClick()) Net.CH.sendToServer(new Net.Msg(Net.TOGGLE));
        if (mc.screen == null && mc.options.keyUse.isDown() && p.getMainHandItem().isEmpty())
            Net.CH.sendToServer(new Net.Msg(Net.RECALL));

        boolean jump = mc.options.keyJump.isDown();
        if (tapTimer > 0) tapTimer--;
        if (MjolnirItem.spinning(p)) {
            if (jump && !jumpWas) {
                if (tapTimer > 0) { flying = !flying; tapTimer = 0; }
                else tapTimer = 8;
            }
        } else flying = false;
        jumpWas = jump;
        if (flying) {
            p.getAbilities().flying = false;
            p.setDeltaMovement(p.getLookAngle().scale(1.1));
            Net.CH.sendToServer(new Net.Msg(Net.FLY));
        }
    }

    // uçarken gövde öne yatar
    @SubscribeEvent public static void before(RenderPlayerEvent.Pre e) {
        rotated = flying && e.getEntity() == Minecraft.getInstance().player;
        if (!rotated) return;
        PoseStack ps = e.getPoseStack();
        float yaw = e.getEntity().getYRot();
        ps.pushPose();
        ps.translate(0, 0.9, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(Math.max(0, Math.min(150, e.getEntity().getXRot() + 80))));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.translate(0, -0.9, 0);
    }

    @SubscribeEvent public static void after(RenderPlayerEvent.Post e) {
        if (rotated) { e.getPoseStack().popPose(); rotated = false; }
    }

    static class Renderer extends EntityRenderer<MjolnirEntity> {
        Renderer(EntityRendererProvider.Context c) { super(c); }

        @Override public void render(MjolnirEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            ps.translate(0, 0.3, 0);
            if (!e.stuck()) ps.mulPose(Axis.XP.rotationDegrees((e.tickCount + partial) * 40));
            ps.scale(1.6f, 1.6f, 1.6f);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(ThorMod.MJOLNIR.get()),
                    ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, ps, buf, e.level(), e.getId());
            ps.popPose();
            super.render(e, yaw, partial, ps, buf, light);
        }

        @Override public ResourceLocation getTextureLocation(MjolnirEntity e) { return TextureAtlas.LOCATION_BLOCKS; }
    }

    @Mod.EventBusSubscriber(modid = ThorMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(ThorMod.THROWN.get(), Renderer::new);
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(LIGHTNING); }
    }
}
