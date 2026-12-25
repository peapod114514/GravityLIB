package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.zero.*;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart hat;
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("TAIL"))
    private void glib$head(LivingEntity e,float limb,float amount,float age,float yaw,float pitch,CallbackInfo ci){
        if (e instanceof Player p && FlightState.oriented(p)) {
            CameraLook look = FlightState.of(p).head;
            float partial = Math.clamp(age - p.tickCount, 0f, 1f);
            head.xRot = (float)Math.toRadians(look.pitch(partial));
            head.yRot = (float)Math.toRadians(look.yaw(partial));
            head.zRot = 0;
            hat.copyFrom(head);
        }
    }
}
