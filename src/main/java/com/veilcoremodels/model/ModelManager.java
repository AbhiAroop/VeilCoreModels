package com.veilcoremodels.model;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.blueprint.Blueprint;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ModelManager {

    private final VeilCoreModelsPlugin plugin;
    private final Map<String, ActiveModel> models = new ConcurrentHashMap<>();
    private final Map<UUID, ModelAttachment> attachments = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(1);

    public ModelManager(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
    }

    public ActiveModel spawnModel(String blueprintId, Location location) {
        Blueprint blueprint = plugin.getBlueprintManager().getBlueprint(blueprintId);
        if (blueprint == null) {
            plugin.getLogger().warning("Blueprint not found: " + blueprintId);
            return null;
        }

        String id = "model_" + idCounter.getAndIncrement();
        ActiveModel model = new ActiveModel(id, blueprint, location);
        model.spawn();
        models.put(id, model);

        String idleAnim = findIdleAnimation(blueprint);
        if (idleAnim != null) {
            plugin.getAnimationManager().playAnimation(model, idleAnim, 1.0f);
        }

        return model;
    }

    public void removeModel(String id) {
        ActiveModel model = models.remove(id);
        if (model != null) {
            plugin.getAnimationManager().removePlayer(id);
            model.destroy();
            // Remove any attachment
            attachments.values().removeIf(a -> a.getModel() == model);
        }
    }

    public void removeModel(ActiveModel model) {
        removeModel(model.getId());
    }

    public void removeAll() {
        for (ActiveModel model : models.values()) {
            plugin.getAnimationManager().removePlayer(model.getId());
            model.destroy();
        }
        models.clear();
        attachments.clear();
    }

    public ModelAttachment attachToEntity(ActiveModel model, LivingEntity entity) {
        model.setAttached(true);
        ModelAttachment attachment = new ModelAttachment(model, entity);
        attachments.put(entity.getUniqueId(), attachment);
        return attachment;
    }

    public void detach(LivingEntity entity) {
        ModelAttachment attachment = attachments.remove(entity.getUniqueId());
        if (attachment != null) {
            removeModel(attachment.getModel());
        }
    }

    public void tickAttachments() {
        var iter = attachments.entrySet().iterator();
        while (iter.hasNext()) {
            var entry = iter.next();
            ModelAttachment attachment = entry.getValue();
            if (!attachment.isValid()) {
                plugin.getAnimationManager().removePlayer(attachment.getModel().getId());
                attachment.getModel().destroy();
                models.remove(attachment.getModel().getId());
                iter.remove();
            } else {
                attachment.tick();
            }
        }
    }

    public void tickFreeModels() {
        for (ActiveModel model : models.values()) {
            if (!model.isAttached()) {
                model.tickGravity();
                model.updateTransforms(true);
            }
        }
    }

    private String findIdleAnimation(Blueprint blueprint) {
        for (String name : blueprint.getAnimations().keySet()) {
            String lower = name.toLowerCase();
            if (lower.equals("idle") || lower.endsWith(".idle") || lower.equals("animation.idle")) {
                return name;
            }
        }
        for (String name : blueprint.getAnimations().keySet()) {
            String lower = name.toLowerCase();
            if (lower.contains("idle")) {
                return name;
            }
        }
        return null;
    }

    public ActiveModel getModel(String id) { return models.get(id); }
    public Map<String, ActiveModel> getModels() { return models; }
    public Map<UUID, ModelAttachment> getAttachments() { return attachments; }

    public ActiveModel getNearestModel(Location location) {
        ActiveModel nearest = null;
        double minDist = Double.MAX_VALUE;
        for (ActiveModel model : models.values()) {
            if (!model.getLocation().getWorld().equals(location.getWorld())) continue;
            double dist = model.getLocation().distanceSquared(location);
            if (dist < minDist) {
                minDist = dist;
                nearest = model;
            }
        }
        return nearest;
    }
}
