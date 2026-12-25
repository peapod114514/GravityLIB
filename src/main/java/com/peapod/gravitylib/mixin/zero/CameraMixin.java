package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.zero.*;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void move(float x,float y,float z);
    @Shadow protected abstract void setRotation(float y,float x,float roll);
    @Inject(method="setup",at=@At("TAIL"))
    private void glib$camera(BlockGetter level,Entity entity,boolean detached,boolean mirrored,float tick,CallbackInfo ci){
        if(!(entity instanceof Player p)||!FlightState.oriented(p))return;
        FlightState state = FlightState.of(p);
        rotation.set(state.head.view(state.orientation(p), tick)).rotateY((float)Math.PI);
        if(mirrored&&detached)rotation.rotateY((float)Math.PI);
        forwards.set(0,0,-1).rotate(rotation);up.set(0,1,0).rotate(rotation);left.set(-1,0,0).rotate(rotation);
        Vec3 eye=FlightState.eye(p,new Vec3(p.xo,p.yo,p.zo).lerp(p.position(),tick));
        setPosition(eye);
        if(detached) {
            Vec3 end=eye.add(-forwards.x*4,-forwards.y*4,-forwards.z*4);
            var hit=p.level().clip(new net.minecraft.world.level.ClipContext(eye,end,net.minecraft.world.level.ClipContext.Block.VISUAL,net.minecraft.world.level.ClipContext.Fluid.NONE,p));
            setPosition(hit.getLocation());
        }
    }
}
