package com.veilcoremodels.api;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.blueprint.Blueprint;
import com.veilcoremodels.model.ActiveModel;
import com.veilcoremodels.model.ModelAttachment;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.Collection;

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
}
