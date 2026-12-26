package com.veilcoremodels.animation;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.model.ActiveModel;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AnimationManager {

    private final VeilCoreModelsPlugin plugin;
    private final Map<String, AnimationPlayer> players = new ConcurrentHashMap<>();
    private BukkitTask tickTask;

    public AnimationManager(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        tickTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void stop() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        players.clear();
    }

    private void tick() {
        for (AnimationPlayer player : players.values()) {
            player.tick();
        }

        plugin.getModelManager().tickAttachments();
    }

    public AnimationPlayer getOrCreatePlayer(ActiveModel model) {
        return players.computeIfAbsent(model.getId(), k -> new AnimationPlayer(model));
    }

    public AnimationPlayer getPlayer(ActiveModel model) {
        return players.get(model.getId());
    }

    public void removePlayer(String modelId) {
        AnimationPlayer player = players.remove(modelId);
        if (player != null) {
            player.stopAll();
        }
    }

    public void playAnimation(ActiveModel model, String animationName, float speed) {
        AnimationPlayer player = getOrCreatePlayer(model);
        player.playAnimation(animationName, speed);
    }

    public void stopAnimation(ActiveModel model, String animationName) {
        AnimationPlayer player = players.get(model.getId());
        if (player != null) {
            if (animationName == null) {
                player.stopAll();
            } else {
                player.stopAnimation(animationName);
            }
        }
    }
}
