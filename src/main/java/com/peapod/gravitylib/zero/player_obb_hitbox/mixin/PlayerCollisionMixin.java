package com.peapod.gravitylib.zero.player_obb_hitbox.mixin;

import com.peapod.gravitylib.zero.FlightAccess;
import com.peapod.gravitylib.zero.FlightState;
import com.peapod.gravitylib.zero.player_obb_hitbox.OrientedCollision;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PlayerCollisionMixin {
    @Inject(method="collide", at=@At("HEAD"), cancellable=true)
    private void glib$orientedCollision(Vec3 movement, CallbackInfoReturnable<Vec3> cir) {
        if ((Object)this instanceof Player p && FlightState.oriented(p)) {
            cir.setReturnValue(OrientedCollision.collide(p, FlightState.of(p).orientation(p), movement));
        }
    }

    @Inject(method="getBoundingBox", at=@At("RETURN"), cancellable=true)
    private void glib$broadPhase(CallbackInfoReturnable<AABB> cir) {
        if ((Object)this instanceof Player p && ((FlightAccess)p).glib$flightState() != null && FlightState.oriented(p)) {
            var state = FlightState.of(p);
            if (state.initialized) cir.setReturnValue(OrientedCollision.enclosingBox(p, state.orientation(p)));
        }
    }
}
