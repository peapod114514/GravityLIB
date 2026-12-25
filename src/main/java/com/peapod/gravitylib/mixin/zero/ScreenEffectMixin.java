package com.peapod.gravitylib.mixin.zero;

import com.peapod.gravitylib.zero.FlightState;
import com.peapod.gravitylib.zero.OrientedEye;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectMixin {
    @Inject(method="getOverlayBlock", at=@At("HEAD"), cancellable=true)
    private static void glib$overlay(Player p, CallbackInfoReturnable<Pair<BlockState, BlockPos>> result) {
        if (!FlightState.oriented(p)) return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var point = camera.getEntity() == p ? camera.getPosition() : FlightState.eye(p, p.position());
        BlockPos pos = OrientedEye.blocking(p, point, .012,
            (state, at) -> state.getRenderShape() != RenderShape.INVISIBLE && state.isViewBlocking(p.level(), at));
        result.setReturnValue(pos == null ? null : Pair.of(p.level().getBlockState(pos), pos));
    }
}
