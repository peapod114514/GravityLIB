package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.damage.SpeedDamage;
import com.peapod.gravitylib.network.GravityNetwork;
import com.peapod.gravitylib.zero.FlightAccess;
import com.peapod.gravitylib.zero.FlightState;
import com.peapod.gravitylib.zero.player_obb_hitbox.OrientedCollision;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerFlightMixin implements FlightAccess {
    @Unique private final FlightState glib$state = new FlightState();
    @Override public FlightState glib$flightState() { return glib$state; }

    @Inject(method="travel",at=@At("HEAD"),cancellable=true)
    private void glib$travel(Vec3 input, CallbackInfo ci) {
        Player player = (Player)(Object)this;
        FlightState state = FlightState.of(player);
        if (!FlightState.active(player)) {
            state.reset();
            return;
        }
        ci.cancel();
        if (player.level().isClientSide && !player.isLocalPlayer() || state.awaitingTeleport) return;
        FlightState.Frame frame;
        if (player instanceof ServerPlayer) {
            frame = state.pollFrame();
            if (frame == null) return;
            if (state.canRotate(player, frame.rotation())) {
                state.acceptRotation(player, frame.rotation());
            } else {
                frame = new FlightState.Frame(frame.sequence(), frame.keys(),
                    new org.joml.Quaternionf(state.orientation(player)), frame.headYaw(), frame.headPitch());
            }
            state.head.remote(frame.headYaw(), frame.headPitch());
        } else {
            Vec3 correction = state.correctionStep();
            if (correction.lengthSqr() > 1e-7) {
                Vec3 before = player.position();
                player.move(MoverType.SELF, correction);
                state.applyCorrection(player.position().subtract(before));
            }
            frame = state.newFrame(player);
        }
        if (FlightState.oriented(player)) {
            Vec3 push = OrientedCollision.pushOut(player, state.orientation(player));
            if (push.lengthSqr() > 0) player.setPos(player.position().add(push));
        }
        Vec3 movement = state.movement(player, frame);
        player.setDeltaMovement(movement);
        Vec3 before = player.position();
        player.move(MoverType.SELF, movement);
        Vec3 actual = player.position().subtract(before);
        state.resolveMovement(movement, actual);
        player.setDeltaMovement(actual);
        if (player instanceof ServerPlayer server) {
            SpeedDamage.onMovement(server, movement, actual);
            server.serverLevel().getChunkSource().move(server);
            GravityNetwork.sendPose(server, frame.sequence());
        } else {
            state.predict(frame, player);
            GravityNetwork.sendInput(player, frame);
        }
    }

    @Inject(method="updatePlayerPose",at=@At("HEAD"),cancellable=true)
    private void glib$standing(CallbackInfo ci) {
        Player player = (Player)(Object)this;
        if (FlightState.active(player)) {
            player.setPose(Pose.STANDING);
            ci.cancel();
        }
    }

    @Inject(method="maybeBackOffFromEdge",at=@At("HEAD"),cancellable=true)
    private void glib$noSneakingEdge(Vec3 movement, MoverType type, CallbackInfoReturnable<Vec3> cir) {
        if (FlightState.active((Player)(Object)this)) cir.setReturnValue(movement);
    }
}
