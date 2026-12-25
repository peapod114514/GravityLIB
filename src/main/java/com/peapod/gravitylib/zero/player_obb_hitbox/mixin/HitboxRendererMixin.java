package com.peapod.gravitylib.zero.player_obb_hitbox.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class HitboxRendererMixin {
    @Shadow private static void renderVector(PoseStack pose, VertexConsumer lines, Vector3f start, Vec3 direction, int color) {
        throw new AssertionError();
    }

    @Inject(method="renderHitbox", at=@At("HEAD"), cancellable=true)
    private static void glib$debugBox(PoseStack pose, VertexConsumer lines, Entity entity,
                                      float partialTick, float red, float green, float blue, CallbackInfo ci) {
        if (!(entity instanceof Player p) || !FlightState.oriented(p)) return;
        double width = p.getBbWidth() * .5;
        double height = p.getBbHeight();
        double pivot = height * .5;
        pose.pushPose();
        pose.translate(0, pivot, 0);
        var state = FlightState.of(p);
        pose.mulPose(state.orientation(p));
        pose.translate(0, -pivot, 0);
        LevelRenderer.renderLineBox(pose, lines, -width, 0, -width, width, height, width, red, green, blue, 1);
        pose.popPose();
        Vec3 eye = FlightState.eye(p, Vec3.ZERO);
        renderVector(pose, lines, new Vector3f((float)eye.x, (float)eye.y, (float)eye.z),
            FlightState.rotate(state.head.view(state.orientation(p), partialTick), 0, 0, 2), 0xff0000ff);
        ci.cancel();
    }
}
