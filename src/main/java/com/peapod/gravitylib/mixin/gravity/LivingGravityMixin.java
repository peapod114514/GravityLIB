package com.peapod.gravitylib.mixin.gravity;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingGravityMixin {
    // Vanilla discards every vertical speed below 0.003 before gravity runs again.
    @ModifyArg(method="aiStep", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V"), index=1)
    private double glib$keepLowGravityVerticalSpeed(double y) {
        LivingEntity entity = (LivingEntity)(Object)this;
        return DataStorage.get(entity.level()).gravity() < 1.0 ? entity.getDeltaMovement().y : y;
    }

    @Inject(method="updateWalkAnimation", at=@At("HEAD"), cancellable=true)
    private void glib$stopZeroGravityWalk(float distance, CallbackInfo ci) {
        if ((Object)this instanceof Player p && DataStorage.get(p.level()).gravity() == 0) {
            p.walkAnimation.setSpeed(0);
            p.walkAnimation.update(0, 1);
            ci.cancel();
        }
    }

    @Inject(method="jumpFromGround",at=@At("HEAD"),cancellable=true)
    private void glib$freeJump(CallbackInfo ci){if((Object)this instanceof Player p&&FlightState.active(p))ci.cancel();}
    // In discrete Minecraft physics gravity and air drag are applied once per tick.
    // Invert the summed trajectory so an ordinary air jump has height H/gravity, not H/gravity².
    @Redirect(method="jumpFromGround",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;getJumpPower()F"))
    private float glib$jumpPower(LivingEntity entity){
        float impulse=getJumpPower();
        double g=DataStorage.get(entity.level()).gravity(), acceleration=entity.getGravity();
        if(g==0||g==1||acceleration<=0||impulse<=0)return impulse;
        double target=glib$height(impulse,acceleration/g)/g;
        if(!Double.isFinite(target))return impulse;
        double lo=0,hi=Math.min(target,Float.MAX_VALUE);
        for(int i=0;i<56;i++){
            double mid=(lo+hi)*.5;
            if(glib$height(mid,acceleration)<target)lo=mid;else hi=mid;
        }
        return (float)hi;
    }
    @org.spongepowered.asm.mixin.Shadow protected abstract float getJumpPower();
    @org.spongepowered.asm.mixin.Unique private static double glib$height(double v,double g){
        if(v<=0)return 0;
        if(g<=0)return v/0.02;
        double drag=0.98, terminal=g*drag/(1-drag);
        if(!Double.isFinite(terminal))return v;
        double ticks=Math.max(1,Math.ceil(Math.log1p(v/terminal)/-Math.log(drag)));
        double height=(v+terminal)*(-Math.expm1(ticks*Math.log(drag)))/(1-drag)-ticks*terminal;
        return Double.isFinite(height)?Math.max(v,height):v;
    }
    @Redirect(method="calculateFallDamage",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double glib$fallAttributes(LivingEntity living,Holder<Attribute> attribute){
        double base=living.getAttributeValue(attribute),g=DataStorage.get(living.level()).gravity();
        if(attribute.equals(Attributes.SAFE_FALL_DISTANCE))return g==0?Float.MAX_VALUE:Math.min(Float.MAX_VALUE,base/g);
        if(attribute.equals(Attributes.FALL_DAMAGE_MULTIPLIER))return base*g;
        return base;
    }
    @Inject(method="calculateFallDamage",at=@At("HEAD"),cancellable=true)
    private void glib$noFall(float distance,float multiplier,CallbackInfoReturnable<Integer> cir){if(DataStorage.get(((LivingEntity)(Object)this).level()).gravity()==0)cir.setReturnValue(0);}
}
