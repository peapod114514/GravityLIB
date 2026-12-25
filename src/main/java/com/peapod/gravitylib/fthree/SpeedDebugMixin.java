package com.peapod.gravitylib.fthree;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DebugScreenOverlay.class)
public abstract class SpeedDebugMixin {
    @Inject(method="getGameInformation", at=@At("RETURN"), cancellable=true)
    private void glib$speed(CallbackInfoReturnable<List<String>> result) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        List<String> lines = result.getReturnValue();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line != null && line.startsWith("XYZ:")) {
                double speed = player.position().distanceTo(new net.minecraft.world.phys.Vec3(player.xo, player.yo, player.zo)) * 20;
                List<String> copy = new ArrayList<>(lines);
                String text = String.format(Locale.ROOT, "Speed: %.3f Blocks/20 Ticks", speed);
                if (i > 0 && "".equals(lines.get(i - 1))) copy.set(i - 1, text);
                else copy.add(i, text);
                result.setReturnValue(copy);
                break;
            }
        }
    }
}
