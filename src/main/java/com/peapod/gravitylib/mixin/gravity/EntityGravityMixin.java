package com.peapod.gravitylib.mixin.gravity;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityGravityMixin {
    @ModifyConstant(method="move", constant=@Constant(doubleValue=1.0e-7, ordinal=1))
    private double glib$smallDisplacement(double minimumSquared) {
        Entity entity = (Entity)(Object)this;
        return DataStorage.get(entity.level()).gravity() < 1.0 ? 0.0 : minimumSquared;
    }

    @Inject(method="getGravity",at=@At("RETURN"),cancellable=true)
    private void glib$gravity(CallbackInfoReturnable<Double> cir){
        Entity e=(Entity)(Object)this;
        double g=DataStorage.get(e.level()).gravity();
        if(g!=1)cir.setReturnValue(cir.getReturnValue()*g);
    }
    @Inject(method="causeFallDamage",at=@At("HEAD"),cancellable=true)
    private void glib$noFall(float distance,float multiplier,net.minecraft.world.damagesource.DamageSource source,CallbackInfoReturnable<Boolean> cir){
        if(DataStorage.get(((Entity)(Object)this).level()).gravity()==0)cir.setReturnValue(false);
    }
    @Inject(method="checkFallDamage",at=@At("HEAD"),cancellable=true)
    private void glib$fallDistance(double y,boolean ground,net.minecraft.world.level.block.state.BlockState state,net.minecraft.core.BlockPos pos,CallbackInfo ci){
        Entity e=(Entity)(Object)this;
        if(DataStorage.get(e.level()).gravity()==0){e.fallDistance=0;ci.cancel();}
    }
    @Inject(method="isInWall", at=@At("HEAD"), cancellable=true)
    private void glib$headInWall(CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof Player p && FlightState.oriented(p)) {
            var point = com.peapod.gravitylib.zero.OrientedEye.suffocationPoint(p);
            cir.setReturnValue(!p.noPhysics && com.peapod.gravitylib.zero.OrientedEye.blocking(p, point, .12,
                (state, pos) -> state.isSuffocating(p.level(), pos)) != null);
        }
    }

    @Inject(method="getViewVector",at=@At("HEAD"),cancellable=true)
    private void glib$look(float tick,CallbackInfoReturnable<Vec3> cir){if((Object)this instanceof Player p&&FlightState.oriented(p))cir.setReturnValue(FlightState.look(p));}
    @Inject(method="getEyePosition()Lnet/minecraft/world/phys/Vec3;",at=@At("HEAD"),cancellable=true)
    private void glib$eye(CallbackInfoReturnable<Vec3> cir){if((Object)this instanceof Player p&&FlightState.oriented(p))cir.setReturnValue(FlightState.eye(p,p.position()));}
    @Inject(method="getEyePosition(F)Lnet/minecraft/world/phys/Vec3;",at=@At("HEAD"),cancellable=true)
    private void glib$eyeInterpolate(float tick,CallbackInfoReturnable<Vec3> cir){if((Object)this instanceof Player p&&FlightState.oriented(p))cir.setReturnValue(FlightState.eye(p,new Vec3(p.xo,p.yo,p.zo).lerp(p.position(),tick)));}
}
