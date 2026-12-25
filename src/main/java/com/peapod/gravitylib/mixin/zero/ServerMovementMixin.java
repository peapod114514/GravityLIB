package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerMovementMixin {
    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;
    @Shadow private int aboveGroundTickCount;
    @Shadow private Vec3 awaitingPositionFromClient;
    @Shadow public abstract void resetPosition();

    @Inject(method="tick", at=@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerPlayer;doTick()V"))
    private void glib$beforeTick(CallbackInfo ci) {
        FlightState state = FlightState.of(player);
        state.awaitingTeleport = awaitingPositionFromClient != null;
        if (DataStorage.get(player.level()).gravity() < 1.0 || FlightState.active(player)) {
            clientIsFloating = false;
            aboveGroundTickCount = 0;
        }
    }

    @Inject(method="tick", at=@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerPlayer;doTick()V", shift=At.Shift.AFTER))
    private void glib$keepServerStep(CallbackInfo ci) {
        // Vanilla restores firstGoodX/Y/Z next. In flight they must be the result of this tick.
        if (FlightState.active(player)) resetPosition();
    }

    @Inject(method="handleMovePlayer", at=@At(value="INVOKE", target="Lnet/minecraft/server/network/ServerGamePacketListenerImpl;updateAwaitingTeleport()Z", shift=At.Shift.AFTER), cancellable=true)
    private void glib$serverAuthority(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        // This is after the vanilla thread, packet validity and teleport checks.
        if (FlightState.active(player) && awaitingPositionFromClient == null) ci.cancel();
    }

    @Inject(method="teleport(DDDFFLjava/util/Set;)V", at=@At("HEAD"))
    private void glib$resetForTeleport(double x, double y, double z, float yaw, float pitch, java.util.Set<?> relative, CallbackInfo ci) {
        FlightState state = FlightState.of(player);
        state.reset();
        state.awaitingTeleport = true;
    }
}
