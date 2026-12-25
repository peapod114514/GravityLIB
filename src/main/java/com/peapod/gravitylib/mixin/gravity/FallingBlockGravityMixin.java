package com.peapod.gravitylib.mixin.gravity;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockGravityMixin {
    @Inject(method="causeFallDamage",at=@At("HEAD"),cancellable=true)
    private void glib$zeroFall(float distance,float multiplier,DamageSource source,CallbackInfoReturnable<Boolean> cir){
        if(DataStorage.get(((FallingBlockEntity)(Object)this).level()).gravity()==0)cir.setReturnValue(false);
    }
    @ModifyConstant(method="causeFallDamage",constant=@Constant(floatValue=1.0F,ordinal=0))
    private float glib$threshold(float base){double g=DataStorage.get(((FallingBlockEntity)(Object)this).level()).gravity();return g==0?Float.MAX_VALUE:(float)(base/g);}
    @Redirect(method="causeFallDamage",at=@At(value="FIELD",target="Lnet/minecraft/world/entity/item/FallingBlockEntity;fallDamagePerDistance:F"))
    private float glib$multiplier(FallingBlockEntity block){return (float)(fallDamagePerDistance*DataStorage.get(block.level()).gravity());}
    @org.spongepowered.asm.mixin.Shadow private float fallDamagePerDistance;
}
