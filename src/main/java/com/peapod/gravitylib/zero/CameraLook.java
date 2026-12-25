package com.peapod.gravitylib.zero;

import org.joml.Quaternionf;

/** Local head angles in degrees, independent of the orientation used for thrust. */
public final class CameraLook {
    private static final int DURATION = 10;
    private float yaw, pitch, startYaw, startPitch;
    private int elapsed = DURATION;
    private boolean held, remote;
    private final Quaternionf anchor = new Quaternionf();

    public void reset() {
        held = remote = false;
        elapsed = DURATION;
        yaw = pitch = startYaw = startPitch = 0;
    }

    public void press(Quaternionf body) {
        if (held) return;
        anchor.set(body);
        yaw = yaw(0);
        pitch = pitch(0);
        held = true;
    }

    public void tick(boolean down, Quaternionf body) {
        if (down) {
            press(body);
        } else if (held) {
            held = false;
            elapsed = 0;
            startYaw = yaw;
            startPitch = pitch;
        } else if (elapsed < DURATION) {
            elapsed++;
        }
    }

    public boolean locked() { return held || elapsed < DURATION; }

    public void turn(double dx, double dy) {
        yaw = clamp(yaw + dx * .15);
        pitch = clamp(pitch + dy * .15);
    }

    private static float clamp(double value) { return (float)Math.max(-90, Math.min(90, value)); }

    private float factor(float partial) {
        float remaining = Math.max(0, 1 - (elapsed + partial) / DURATION);
        return remaining * remaining * remaining;
    }

    public float yaw(float partial) { return held ? yaw : startYaw * factor(partial); }
    public float pitch(float partial) { return held ? pitch : startPitch * factor(partial); }

    public Quaternionf view(Quaternionf body, float partial) {
        return new Quaternionf(locked() && !remote ? anchor : body)
            .rotateY((float)Math.toRadians(-yaw(partial))).rotateX((float)Math.toRadians(pitch(partial)));
    }

    public void remote(float yaw, float pitch) {
        held = remote = true;
        this.yaw = yaw;
        this.pitch = pitch;
    }
}
