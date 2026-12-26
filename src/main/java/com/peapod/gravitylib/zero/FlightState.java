package com.peapod.gravitylib.zero;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.zero.player_obb_hitbox.OrientedCollision;
import java.util.ArrayDeque;
import java.util.ArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class FlightState {
    private static final int MAX_PENDING = 64;
    private static final double FULL_TURN = 2 * Math.PI;
    public final Quaternionf rotation = new Quaternionf();
    public final CameraLook head = new CameraLook();
    public boolean initialized;
    public int keys;
    public boolean awaitingTeleport;
    public Vec3 momentum;
    private Level level;
    private DataStorage.Settings settings;
    private int outgoingSequence;
    private int lastReceivedSequence;
    private float yawInput;
    private final ArrayDeque<Frame> input = new ArrayDeque<>();
    private final ArrayList<Prediction> predictions = new ArrayList<>();
    private Vec3 correction = Vec3.ZERO;

    public record Frame(int sequence, int keys, Quaternionf rotation, float headYaw, float headPitch, float yawInput) {}
    private record Prediction(int sequence, Quaternionf rotation, Vec3 position, Vec3 momentum) {}

    private static boolean eligible(Player p) {
        return (!(p instanceof ServerPlayer server) || server.gameMode != null)
            && !p.isSpectator() && !p.isPassenger() && !p.isSleeping() && p.isAlive();
    }

    public static boolean oriented(Player p) {
        return eligible(p) && DataStorage.get(p.level()).zeroGravityControl();
    }

    public static boolean active(Player p) {
        var settings = DataStorage.get(p.level());
        return eligible(p) && (settings.zeroGravityControl() || settings.gravity() == 0);
    }

    public static FlightState of(Player p) {
        var state = ((FlightAccess)p).glib$flightState();
        var settings = DataStorage.get(p.level());
        if (state.level != p.level() || !settings.equals(state.settings)) {
            if (state.level != p.level()) state.lastReceivedSequence = 0;
            state.reset();
            state.level = p.level();
            state.settings = settings;
        }
        return state;
    }

    public void reset() {
        initialized = false;
        keys = 0;
        momentum = null;
        yawInput = 0;
        rotation.identity();
        head.reset();
        input.clear();
        predictions.clear();
        correction = Vec3.ZERO;
    }

    public static Quaternionf vanillaOrientation(Player p) {
        return new Quaternionf().rotationYXZ((float)Math.toRadians(-p.getYRot()), (float)Math.toRadians(p.getXRot()), 0);
    }

    public Quaternionf orientation(Player p) {
        if (!initialized) {
            rotation.set(vanillaOrientation(p));
            if (oriented(p) && !OrientedCollision.fits(p, rotation)) {
                rotation.rotationY((float)Math.toRadians(-p.getYRot()));
            }
            initialized = true;
        }
        return rotation;
    }

    public static Vec3 rotate(Quaternionf q, double x, double y, double z) {
        Vector3f v = q.transform(new Vector3f((float)x, (float)y, (float)z));
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 look(Player p) {
        var state = of(p);
        return rotate(state.head.view(state.orientation(p), 0), 0, 0, 1);
    }
    public static Vec3 eye(Player p, Vec3 feet) {
        double center = p.getBbHeight() * .5;
        return feet.add(0, center, 0).add(rotate(of(p).orientation(p), 0, p.getEyeHeight() - center, 0));
    }

    public boolean canRotate(Player p, Quaternionf q) {
        return !oriented(p) || OrientedCollision.canRotate(p, q);
    }

    public void recordYawInput(float radians) {
        // 累计值按整圈折回，跳过旧输入帧时也能保留净偏航角。
        yawInput = (float)((yawInput + (double)radians) % FULL_TURN);
    }

    public void acceptFrameRotation(Player p, Frame frame) {
        if (!oriented(p) || canRotate(p, frame.rotation())) {
            acceptRotation(p, frame.rotation());
        } else {
            // 服务器上无法挤出时，只应用真正的偏航输入，不从最终朝向猜测轴。
            float yawDelta = (float)Math.IEEEremainder(frame.yawInput() - (double)yawInput, FULL_TURN);
            if (yawDelta != 0) {
                Quaternionf yawOnly = new Quaternionf(orientation(p)).rotateY(yawDelta).normalize();
                acceptRotation(p, yawOnly);
            }
        }
        yawInput = frame.yawInput();
    }

    public void acceptRotation(Player p, Quaternionf q) {
        rotation.set(q);
        initialized = true;
        Vec3 f = rotate(rotation, 0, 0, 1);
        p.setYRot((float)Math.toDegrees(Math.atan2(-f.x, f.z)));
        p.setXRot((float)Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -f.y)))));
    }

    public Frame newFrame(Player player) {
        return new Frame(++outgoingSequence, keys, oriented(player) ? new Quaternionf(orientation(player)) : vanillaOrientation(player),
            head.yaw(0), head.pitch(0), yawInput);
    }

    public void enqueue(int sequence, int keys, Quaternionf rotation, float yaw, float pitch, float yawInput) {
        if (awaitingTeleport || sequence - lastReceivedSequence <= 0) return;
        lastReceivedSequence = sequence;
        if (input.size() == MAX_PENDING) input.removeFirst();
        input.addLast(new Frame(sequence, keys, rotation, yaw, pitch, yawInput));
    }

    public Frame pollFrame() { return input.pollFirst(); }

    public void predict(Frame frame, Player p) {
        if (predictions.size() == MAX_PENDING) predictions.removeFirst();
        predictions.addLast(new Prediction(frame.sequence, frame.rotation, p.position(), momentum));
    }

    public void confirm(Player p, int sequence, Quaternionf serverRotation, Vec3 position, Vec3 serverMomentum) {
        // Compare snapshots with the same input, not a delayed server position with today's player position.
        while (!predictions.isEmpty() && sequence - predictions.getFirst().sequence >= 0) {
            var predicted = predictions.removeFirst();
            if (predicted.sequence != sequence) continue;
            if (oriented(p) && Math.abs(rotation.dot(predicted.rotation)) >= 1.0 - 1e-6
                && Math.abs(rotation.dot(serverRotation)) < 1.0 - 1e-6
                ) {
                acceptRotation(p, serverRotation);
            }
            correction = position.subtract(predicted.position);
            if (correction.lengthSqr() < 0.0004) correction = Vec3.ZERO;
            Vec3 difference = serverMomentum.subtract(predicted.momentum);
            if (momentum != null && difference.lengthSqr() > 0.0004) {
                momentum = momentum.add(difference);
                predictions.replaceAll(prediction -> new Prediction(prediction.sequence, prediction.rotation, prediction.position, prediction.momentum.add(difference)));
            }
            if (correction.lengthSqr() > 16) {
                // Large divergences cannot be corrected by sliding (e.g. on opposite sides of a wall).
                p.setPos(p.position().add(correction));
                offsetPredictions(correction);
                correction = Vec3.ZERO;
            }
            return;
        }
    }

    private void offsetPredictions(Vec3 change) {
        predictions.replaceAll(prediction -> new Prediction(prediction.sequence, prediction.rotation, prediction.position.add(change), prediction.momentum));
    }

    public Vec3 correctionStep() {
        return correction.lengthSqr() > 0.0625 ? correction.normalize().scale(.25) : correction;
    }

    public void applyCorrection(Vec3 applied) {
        correction = correction.subtract(applied);
        if (applied.lengthSqr() != 0) offsetPredictions(applied);
    }

    public Vec3 movement(Player p, Frame frame) {
        int x = ((frame.keys & 4) != 0 ? 1 : 0) - ((frame.keys & 8) != 0 ? 1 : 0);
        int y = ((frame.keys & 16) != 0 ? 1 : 0) - ((frame.keys & 32) != 0 ? 1 : 0);
        int z = ((frame.keys & 1) != 0 ? 1 : 0) - ((frame.keys & 2) != 0 ? 1 : 0);
        Quaternionf q = oriented(p) ? orientation(p) : frame.rotation;
        if (settings.gravity() == 0) {
            if (momentum == null) momentum = p.getDeltaMovement();
            // 0.1 blocks/tick of velocity gained in ten ticks, also for diagonal thrust.
            double thrust = .01 / Math.sqrt(Math.max(1, x*x + y*y + z*z));
            momentum = momentum.add(rotate(q, x * thrust, y * thrust, z * thrust));
            return momentum;
        }
        if (momentum == null) momentum = new Vec3(0, p.getDeltaMovement().y, 0);
        // With gravity on, only falling speed carries over. Keys request local motion, not thrust.
        momentum = new Vec3(0, (momentum.y - p.getGravity()) * .98, 0);
        double planar = p.getSpeed() / Math.max(1, Math.hypot(x, z));
        return rotate(q, x * planar, y * .22, z * planar).add(momentum);
    }

    public void resolveMovement(Vec3 requested, Vec3 actual) {
        if (settings.gravity() == 0) {
            momentum = new Vec3(clipSpeed(requested.x, actual.x), clipSpeed(requested.y, actual.y), clipSpeed(requested.z, actual.z));
        } else if (momentum.y * (requested.y - actual.y) > 1.0e-12) {
            momentum = Vec3.ZERO;
        }
    }

    private static double clipSpeed(double requested, double actual) {
        if (Math.abs(requested - actual) < 1.0e-7) return requested;
        return requested * actual > 0 ? Math.copySign(Math.min(Math.abs(actual), Math.abs(requested)), requested) : 0;
    }
}
