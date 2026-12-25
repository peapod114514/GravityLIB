package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.zero.*;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method="setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",at=@At("HEAD"),cancellable=true)
    private void glib$body(AbstractClientPlayer p,PoseStack pose,float age,float yaw,float tick,float scale,CallbackInfo ci){
        if(!FlightState.oriented(p))return;
        double pivot=p.getBbHeight()*.5;
        pose.translate(0,pivot,0);
        pose.mulPose(new org.joml.Quaternionf(FlightState.of(p).orientation(p)).rotateY((float)Math.PI));
        pose.translate(0,-pivot,0);
        ci.cancel();
    }
}
