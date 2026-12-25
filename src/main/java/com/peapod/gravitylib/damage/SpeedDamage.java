package com.peapod.gravitylib.damage;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Applies the zero-gravity high-speed wall impact damage. */
public final class SpeedDamage {
    private static final double BASE_SPEED = 45.0;
    private static final double SPEED_STEP = 5.0;
    private static final float BASE_DAMAGE = 8.0f;
    private static final float DAMAGE_STEP = 2.0f;

    private SpeedDamage() {}

    public static void onMovement(ServerPlayer player, Vec3 requested, Vec3 actual) {
        if (DataStorage.get(player.level()).gravity() != 0.0
            || !isDamageableMode(player)
            || requested.lengthSqr() <= actual.lengthSqr() + 1.0e-8
            || !player.horizontalCollision && !player.verticalCollision) {
            return;
        }

        double speed = requested.length() * 20.0;
        if (speed <= BASE_SPEED) return;
        int steps = (int)Math.floor((speed - BASE_SPEED) / SPEED_STEP);
        float damage = BASE_DAMAGE + steps * DAMAGE_STEP;
        player.hurt(player.damageSources().flyIntoWall(), damage);
    }

    private static boolean isDamageableMode(ServerPlayer player) {
        GameType gameType = player.gameMode.getGameModeForPlayer();
        return gameType == GameType.SURVIVAL || gameType == GameType.ADVENTURE;
    }
}
