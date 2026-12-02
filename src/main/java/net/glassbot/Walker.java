package net.glassbot;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Straight-line walker: turns smoothly, sprints when far, jumps when stuck, and reports "hopeless"
 * when it makes no progress so jobs can give up instead of pushing into a wall forever.
 */
final class Walker {
    private final MinecraftClient mc;
    private double lastX, lastZ, bestDist = 1e9;
    private int stuck, sinceBest;

    Walker(MinecraftClient mc) { this.mc = mc; }

    void reset() { stuck = 0; sinceBest = 0; bestDist = 1e9; }

    boolean hopeless() { return sinceBest > 100; }   // ~5 seconds without getting closer

    /** Returns true once the player's eyes are within `reach` of the target (and stops walking). */
    boolean step(Vec3d target, double reach) {
        ClientPlayerEntity p = mc.player;
        Vec3d eye = new Vec3d(p.getX(), p.getEyeY(), p.getZ());
        double dist = eye.distanceTo(target);
        if (dist <= reach) { stop(); return true; }

        if (dist < bestDist - 0.3) { bestDist = dist; sinceBest = 0; } else sinceBest++;

        double dx = target.x - p.getX(), dz = target.z - p.getZ();
        float want = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
        float diff = MathHelper.wrapDegrees(want - p.getYaw());
        p.setYaw(p.getYaw() + MathHelper.clamp(diff, -40.0f, 40.0f));   // smooth turning
        mc.options.forwardKey.setPressed(Math.abs(diff) < 60.0f);
        mc.options.sprintKey.setPressed(dist > 7 && p.getHungerManager().getFoodLevel() > 6);

        double moved = Math.hypot(p.getX() - lastX, p.getZ() - lastZ);
        stuck = moved < 0.02 ? stuck + 1 : 0;
        mc.options.jumpKey.setPressed(stuck > 6);
        lastX = p.getX();
        lastZ = p.getZ();
        return false;
    }

    void stop() {
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
        mc.options.sprintKey.setPressed(false);
        stuck = 0;
    }
}
