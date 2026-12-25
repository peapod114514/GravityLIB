package com.peapod.gravitylib.mixin.gravity;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecartTNT.class)
public abstract class TntMinecartGravityMixin {
    @Inject(method="causeFallDamage",at=@At("HEAD"),cancellable=true)
    private void glib$zeroFall(float distance,float multiplier,DamageSource source,CallbackInfoReturnable<Boolean> cir){
        if(DataStorage.get(((MinecartTNT)(Object)this).level()).gravity()==0)cir.setReturnValue(false);
    }
    @ModifyConstant(method="causeFallDamage",constant=@Constant(floatValue=3.0F))
    private float glib$threshold(float base){double g=DataStorage.get(((MinecartTNT)(Object)this).level()).gravity();return g==0?Float.MAX_VALUE:(float)(base/g);}
}
