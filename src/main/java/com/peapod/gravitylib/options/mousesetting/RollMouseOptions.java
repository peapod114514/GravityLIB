package com.peapod.gravitylib.options.mousesetting;

import net.minecraft.client.OptionInstance;

public final class RollMouseOptions {
    public static final OptionInstance<Boolean> INVERT_Z = OptionInstance.createBoolean("options.invertMouseZ", false);
    public static final OptionInstance<Boolean> INVERT_Z_IN_TPF = OptionInstance.createBoolean("options.invertMouseZInTPF", true);
    private RollMouseOptions() {}
}
