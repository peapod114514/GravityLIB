package com.peapod.gravitylib.zero.player_obb_hitbox.mixin;

import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class ClientCollisionMixin {
    @WrapOperation(method="aiStep", at=@At(value="INVOKE", target="Lnet/minecraft/client/player/LocalPlayer;canPlayerFitWithinBlocksAndEntitiesWhen(Lnet/minecraft/world/entity/Pose;)Z"))
    private boolean glib$ignoreUprightCrouchCheck(LocalPlayer player, Pose pose, Operation<Boolean> vanilla) {
        if (FlightState.oriented(player) && pose == Pose.STANDING) return true;
        return vanilla.call(player, pose);
    }

    @Inject(method="moveTowardsClosestSpace", at=@At("HEAD"), cancellable=true)
    private void glib$noUprightPushOut(double x, double z, CallbackInfo ci) {
        // This vanilla routine samples the corners of an upright player and can push a valid OBB out of free space.
        if (FlightState.oriented((LocalPlayer)(Object)this)) ci.cancel();
    }
}
