package com.peapod.gravitylib.zero;

import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Uses the occupied part of a block, not the entire space above a vanilla upright player. */
public final class OrientedEye {
    private OrientedEye() {}

    public static Vec3 suffocationPoint(Player p) {
        var state = FlightState.of(p);
        return FlightState.eye(p, p.position()).subtract(FlightState.rotate(state.orientation(p), 0, .10, 0));
    }

    public static BlockPos blocking(Player p, Vec3 center, double diameter, BiPredicate<BlockState, BlockPos> predicate) {
        AABB probe = AABB.ofSize(center, diameter, diameter, diameter);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(probe.minX, probe.minY, probe.minZ),
            BlockPos.containing(probe.maxX, probe.maxY, probe.maxZ))) {
            var block = p.level().getBlockState(pos);
            if (!predicate.test(block, pos)) continue;
            for (AABB box : block.getCollisionShape(p.level(), pos).toAabbs()) {
                if (box.move(pos.getX(), pos.getY(), pos.getZ()).intersects(probe)) return pos.immutable();
            }
        }
        return null;
    }
}
