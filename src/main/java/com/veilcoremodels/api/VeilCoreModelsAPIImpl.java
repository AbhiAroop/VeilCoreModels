package com.veilcoremodels.api;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.animation.AnimationPlayer;
import com.veilcoremodels.blueprint.Blueprint;
import com.veilcoremodels.model.ActiveModel;
import com.veilcoremodels.model.ModelAttachment;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import org.bukkit.entity.ItemDisplay;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class VeilCoreModelsAPIImpl implements VeilCoreModelsAPI {

    private final VeilCoreModelsPlugin plugin;

    public VeilCoreModelsAPIImpl(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public ActiveModel spawnModel(String blueprintId, Location location) {
        return plugin.getModelManager().spawnModel(blueprintId, location);
    }

    @Override
    public void removeModel(ActiveModel model) {
        plugin.getModelManager().removeModel(model);
    }

    @Override
    public void playAnimation(ActiveModel model, String animationName, float speed) {
        plugin.getAnimationManager().playAnimation(model, animationName, speed);
    }

    @Override
    public void stopAnimation(ActiveModel model, String animationName) {
        plugin.getAnimationManager().stopAnimation(model, animationName);
    }

    @Override
    public boolean isPlayingAnimation(ActiveModel model, String animationName) {
        AnimationPlayer player = plugin.getAnimationManager().getPlayer(model);
        return player != null && player.hasAnimation(animationName);
    }

    @Override
    public ModelAttachment attachToEntity(ActiveModel model, LivingEntity entity) {
        return plugin.getModelManager().attachToEntity(model, entity);
    }

    @Override
    public void detach(LivingEntity entity) {
        plugin.getModelManager().detach(entity);
    }

    @Override
    public Blueprint getBlueprint(String id) {
        return plugin.getBlueprintManager().getBlueprint(id);
    }

    @Override
    public Collection<String> getLoadedBlueprints() {
        return plugin.getBlueprintManager().getBlueprints().keySet();
    }

    @Override
    public Collection<ActiveModel> getActiveModels() {
        return plugin.getModelManager().getModels().values();
    }

    @Override
    public void setModelGlowing(ActiveModel model, boolean glowing) {
        if (model != null) {
            model.setGlowing(glowing);
        }
    }

    @Override
    public List<ItemDisplay> getModelDisplayEntities(ActiveModel model) {
        if (model == null) return Collections.emptyList();
        return model.getDisplayEntities();
    }
}
