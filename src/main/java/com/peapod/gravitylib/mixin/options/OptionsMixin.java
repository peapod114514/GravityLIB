package com.peapod.gravitylib.mixin.options;

import com.peapod.gravitylib.options.mousesetting.RollMouseOptions;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public abstract class OptionsMixin {
    @Inject(method="processOptions", at=@At("TAIL"))
    private void glib$saveRoll(Options.FieldAccess fields, CallbackInfo ci) {
        fields.process("invertZMouse", RollMouseOptions.INVERT_Z);
        fields.process("invertZMouseInTPF", RollMouseOptions.INVERT_Z_IN_TPF);
    }
}
