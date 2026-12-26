package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.zero.ClientFlight;
import com.peapod.gravitylib.zero.FlightState;
import com.peapod.gravitylib.options.mousesetting.RollMouseOptions;

import net.minecraft.world.entity.Entity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class ClientTurnMixin {
    @Inject(method="turn",at=@At("HEAD"),cancellable=true)
    private void glib$turn(double yaw,double pitch,CallbackInfo ci){
        if(!((Object)this instanceof LocalPlayer p)||!FlightState.oriented(p))return;
        FlightState s=FlightState.of(p);
        Quaternionf q=new Quaternionf(s.orientation(p));
        float x=(float)Math.toRadians(pitch*.15),y=(float)Math.toRadians(yaw*.15);
        ci.cancel();
        if (ClientFlight.CAMERA_ROTATE.isDown()) {
            s.head.press(q);
            s.head.turn(yaw, pitch);
            return;
        }
        if (s.head.locked()) return;
        if (ClientFlight.ROLL_LOCK.isDown()) {
            boolean invert = RollMouseOptions.INVERT_Z.get();
            if (RollMouseOptions.INVERT_Z_IN_TPF.get()
                && Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
                invert = !invert;
            }
            q.rotateZ(invert ? -y : y).rotateX(x).normalize();
            if (!s.canRotate(p, q)) return;
        } else {
            // 鼠标水平移动是偏航，对应玩家局部 Y 轴；俯仰仍需通过碰撞检查。
            q.rotateY(-y).normalize();
            s.recordYawInput(-y);
            if (x != 0) {
                Quaternionf tilted = new Quaternionf(q).rotateX(x).normalize();
                if (s.canRotate(p, tilted)) q = tilted;
            }
        }
        s.acceptRotation(p,q);
        p.yRotO=p.getYRot();
        p.xRotO=p.getXRot();
    }
}
