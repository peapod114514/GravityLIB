package com.peapod.gravitylib.mixin.options;

import com.peapod.gravitylib.options.mousesetting.RollMouseOptions;
import java.util.Arrays;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(MouseSettingsScreen.class)
public abstract class MouseSettingsMixin {
    @ModifyArg(method="addOptions", at=@At(value="INVOKE", target="Lnet/minecraft/client/gui/components/OptionsList;addSmall([Lnet/minecraft/client/OptionInstance;)V"))
    private OptionInstance<?>[] glib$addRoll(OptionInstance<?>[] options) {
        var result = Arrays.copyOf(options, options.length + 2);
        result[options.length] = RollMouseOptions.INVERT_Z;
        result[options.length + 1] = RollMouseOptions.INVERT_Z_IN_TPF;
        return result;
    }
}
