package com.veilcoremodels.model;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

public class ModelAttachment {

    private static final float MAX_TURN_PER_TICK = 25f;
    private final ActiveModel model;
    private final LivingEntity entity;
    private LivingEntity facingTarget;
    private boolean frozen;

    public ModelAttachment(ActiveModel model, LivingEntity entity) {
        this.model = model;
        this.entity = entity;
    }

    /** Follow a combat target independently of the carrier's navigation. Pass null to resume normal facing. */
    public void setFacingTarget(LivingEntity target) {
        facingTarget = target;
    }

    public void tick() {
        if (frozen) {
            model.updateTransforms();
            return;
        }
        if (entity.isDead() || !entity.isValid()) {
            model.destroy();
            return;
        }

        Location loc = entity.getLocation();
        float targetYaw = loc.getYaw();
        if (facingTarget != null) {
            if (!facingTarget.isValid() || facingTarget.isDead() || facingTarget.getWorld() != entity.getWorld()) {
                facingTarget = null;
            } else {
                targetYaw = yawTowards(loc, facingTarget.getLocation(), model.getYaw());
            }
        }

        model.setYaw(turnTowards(model.getYaw(), targetYaw));
        model.teleport(loc);
    }

    static float yawTowards(Location from, Location to, float currentYaw) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        if (dx * dx + dz * dz < 1.0e-6) return currentYaw;
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    static float turnTowards(float current, float target) {
        float delta = Location.normalizeYaw(target - current);
        return Location.normalizeYaw(current + Math.clamp(delta, -MAX_TURN_PER_TICK, MAX_TURN_PER_TICK));
    }

    public ActiveModel getModel() { return model; }
    public LivingEntity getEntity() { return entity; }

    /** Keep rendering at the last synced position while the terminal animation plays. */
    public void freeze() {
        frozen = true;
        facingTarget = null;
    }

    public boolean isValid() {
        return frozen || (entity.isValid() && !entity.isDead());
    }
}
