package com.veilcoremodels.model;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

public class ModelAttachment {

    private final ActiveModel model;
    private final LivingEntity entity;

    public ModelAttachment(ActiveModel model, LivingEntity entity) {
        this.model = model;
        this.entity = entity;
    }

    public void tick() {
        if (entity.isDead() || !entity.isValid()) {
            model.destroy();
            return;
        }

        Location loc = entity.getLocation();
        model.setYaw(loc.getYaw());
        model.teleport(loc);
    }

    public ActiveModel getModel() { return model; }
    public LivingEntity getEntity() { return entity; }

    public boolean isValid() {
        return entity.isValid() && !entity.isDead();
    }
}
