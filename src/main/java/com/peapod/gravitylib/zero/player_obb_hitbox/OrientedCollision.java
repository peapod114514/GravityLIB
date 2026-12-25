package com.peapod.gravitylib.zero.player_obb_hitbox;

import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import java.util.ArrayList;
import java.util.List;

/** Continuous separating-axis collision against block voxel boxes. The feet position remains vanilla's anchor. */
public final class OrientedCollision {
    private static final Vec3[] WORLD = {new Vec3(1,0,0), new Vec3(0,1,0), new Vec3(0,0,1)};
    private final Vec3[] axes;
    private final double[] half;
    private final Vec3 center, extent;
    private OrientedCollision(Player p, Quaternionf q) {
        this(p, q, Vec3.ZERO);
    }
    private OrientedCollision(Player p, Quaternionf q, Vec3 offset) {
        double w = p.getBbWidth() * .5, h = p.getBbHeight() * .5;
        center = p.position().add(0,h,0).add(offset);
        half = new double[]{w,h,w};
        axes = new Vec3[]{FlightState.rotate(q,1,0,0),FlightState.rotate(q,0,1,0),FlightState.rotate(q,0,0,1)};
        extent = new Vec3(radius(WORLD[0]),radius(WORLD[1]),radius(WORLD[2]));
    }
    private double radius(Vec3 a) { return Math.abs(a.dot(axes[0]))*half[0]+Math.abs(a.dot(axes[1]))*half[1]+Math.abs(a.dot(axes[2]))*half[2]; }
    private AABB bounds(Vec3 c) { return new AABB(c.subtract(extent), c.add(extent)); }
    public static AABB enclosingBox(Player p, Quaternionf q) { OrientedCollision obb=new OrientedCollision(p,q);return obb.bounds(obb.center); }
    private List<Vec3> testAxes() {
        List<Vec3> list = new ArrayList<>(15);
        for (Vec3 a : axes) list.add(a);
        for (Vec3 a : WORLD) list.add(a);
        for (Vec3 a : axes) for (Vec3 b : WORLD) {
            Vec3 cross = a.cross(b);
            double length = cross.length();
            if (length > 1e-8) list.add(cross.scale(1.0 / length));
        }
        return list;
    }
    private double boxRadius(AABB box, Vec3 a) { return (Math.abs(a.x)*box.getXsize()+Math.abs(a.y)*box.getYsize()+Math.abs(a.z)*box.getZsize())*.5; }
    public static boolean fits(Player p, Quaternionf q) {
        return fitsAt(p, q, Vec3.ZERO);
    }

    private static boolean fitsAt(Player p, Quaternionf q, Vec3 offset) {
        OrientedCollision obb = new OrientedCollision(p, q, offset);
        List<Vec3> axes = obb.testAxes();
        for (var shape : collisionShapes(p, obb.bounds(obb.center))) for (AABB box : shape.toAabbs()) {
            boolean intersects = true;
            for (Vec3 axis : axes) {
                if (Math.abs(obb.center.subtract(box.getCenter()).dot(axis)) >= obb.radius(axis)+obb.boxRadius(box,axis)-1e-6) { intersects=false; break; }
            }
            if (intersects) return false;
        }
        return true;
    }

    public static boolean canRotate(Player p, Quaternionf q) {
        if (p.noPhysics) return true;
        Vec3 push = pushOut(p, q);
        return fitsAt(p, q, push);
    }
    private static Iterable<VoxelShape> collisionShapes(Player p, AABB bounds) {
        var border = p.level().getWorldBorder();
        return com.google.common.collect.Iterables.concat(p.level().getCollisions(p, bounds),
            border.isInsideCloseToBorder(p, bounds)
                ? List.of(Shapes.joinUnoptimized(border.getCollisionShape(), Shapes.create(bounds), BooleanOp.AND))
                : List.of());
    }

    // Minimum translation on a separating axis. A null result means there is already a gap.
    private Vec3 separation(Vec3 c, AABB box, List<Vec3> candidates) {
        Vec3 delta = c.subtract(box.getCenter());
        double smallest = Double.POSITIVE_INFINITY;
        Vec3 normal = Vec3.ZERO;
        for (Vec3 axis : candidates) {
            double distance = delta.dot(axis);
            double depth = radius(axis) + boxRadius(box, axis) - Math.abs(distance);
            if (depth <= 1e-6) return null;
            if (depth < smallest) {
                smallest = depth;
                normal = distance < 0 ? axis.scale(-1) : axis;
            }
        }
        return normal.scale(smallest + 2e-6);
    }

    // Resolve rotation separately from thrust. Iterate because pushing off one face may touch another.
    public static Vec3 pushOut(Player p, Quaternionf hull) {
        if (p.noPhysics) return Vec3.ZERO;
        OrientedCollision obb = new OrientedCollision(p, hull);
        List<Vec3> candidates = obb.testAxes();
        Vec3 offset = Vec3.ZERO;
        Vec3 best = Vec3.ZERO;
        double bestDepth = Double.POSITIVE_INFINITY;
        for (int pass = 0; pass < 12; pass++) {
            Vec3 c = obb.center.add(offset);
            Vec3 push = Vec3.ZERO;
            for (var shape : collisionShapes(p, obb.bounds(c))) for (AABB box : shape.toAabbs()) {
                Vec3 shift = obb.separation(c, box, candidates);
                if (shift != null && shift.lengthSqr() > push.lengthSqr()) push = shift;
            }
            if (push.lengthSqr() == 0) return offset;
            if (push.lengthSqr() < bestDepth) {
                bestDepth = push.lengthSqr();
                best = offset;
            }
            // Check the push against other blocks; don't jump through a neighboring wall.
            Hit stop = null;
            for (var shape : collisionShapes(p, obb.bounds(c).expandTowards(push).inflate(1e-6))) {
                for (AABB box : shape.toAabbs()) {
                    if (obb.separation(c, box, candidates) != null) continue;
                    Hit hit = obb.sweep(c, push, box, candidates);
                    if (hit != null && (stop == null || hit.time < stop.time)) stop = hit;
                }
            }
            if (stop != null) push = push.scale(Math.max(0, stop.time - 1e-6 / push.length()));
            if (push.lengthSqr() < 1e-12) break;
            offset = offset.add(push);
            if (offset.lengthSqr() > 0.81) break;
        }
        return best;
    }

    private record Hit(double time, Vec3 normal) {}
    private Hit sweep(Vec3 c, Vec3 move, AABB box, List<Vec3> candidates) {
        Vec3 separation = c.subtract(box.getCenter());
        double enter = Double.NEGATIVE_INFINITY, exit = 1;
        Vec3 normal = Vec3.ZERO;
        for (Vec3 axis : candidates) {
            double r = Math.max(0,radius(axis)+boxRadius(box,axis)-1e-7);
            double s = separation.dot(axis), v = move.dot(axis);
            if (Math.abs(v)<1e-10) { if (Math.abs(s)>=r) return null; continue; }
            double t1=(-r-s)/v, t2=(r-s)/v;
            double a=Math.min(t1,t2), b=Math.max(t1,t2);
            if (a>enter) { enter=a; normal=axis.scale(v>0?-1:1); }
            exit=Math.min(exit,b);
            if (enter>exit) return null;
        }
        if (enter < -1e-5) {
            Vec3 outward = separation(c, box, candidates);
            if (outward != null && move.dot(outward) < -1e-10) {
                return new Hit(0, outward.scale(1 / outward.length()));
            }
            return null;
        }
        if (enter>1 || exit<=0) return null;
        return new Hit(Math.max(enter,0),normal);
    }
    public static Vec3 collide(Player p, Quaternionf q, Vec3 move) {
        if (p.noPhysics || move.lengthSqr()<1e-16) return move;
        OrientedCollision obb = new OrientedCollision(p,q);
        Vec3 remaining=move, total=Vec3.ZERO;
        List<Vec3> candidates=obb.testAxes();
        // Iterate contact planes to slide instead of sticking to walls. No artificial velocity cap.
        for (int i=0;i<4 && remaining.lengthSqr()>1e-16;i++) {
            Vec3 c=obb.center.add(total);
            AABB broad=obb.bounds(c).expandTowards(remaining).inflate(1e-6);
            Hit nearest=null;
            for (var shape : collisionShapes(p, broad)) for (AABB box : shape.toAabbs()) {
                Hit hit=obb.sweep(c,remaining,box,candidates);
                if (hit!=null && (nearest==null || hit.time<nearest.time)) nearest=hit;
            }
            if (nearest==null) return total.add(remaining);
            double time=Math.max(0,nearest.time-1e-6/Math.max(remaining.length(),1e-6));
            total=total.add(remaining.scale(time));
            remaining=remaining.scale(1-time);
            double into=remaining.dot(nearest.normal);
            if (into<0) remaining=remaining.subtract(nearest.normal.scale(into));
        }
        return total;
    }
}
