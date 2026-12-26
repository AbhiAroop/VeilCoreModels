package com.veilcoremodels.api;

import com.veilcoremodels.blueprint.Blueprint;
import com.veilcoremodels.model.ActiveModel;
import com.veilcoremodels.model.ModelAttachment;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import org.bukkit.entity.ItemDisplay;

import java.util.Collection;
import java.util.List;

public interface VeilCoreModelsAPI {

    ActiveModel spawnModel(String blueprintId, Location location);

    void removeModel(ActiveModel model);

    void playAnimation(ActiveModel model, String animationName, float speed);

    void stopAnimation(ActiveModel model, String animationName);

    boolean isPlayingAnimation(ActiveModel model, String animationName);

    ModelAttachment attachToEntity(ActiveModel model, LivingEntity entity);

    void detach(LivingEntity entity);

    Blueprint getBlueprint(String id);

    Collection<String> getLoadedBlueprints();

    Collection<ActiveModel> getActiveModels();

    void setModelGlowing(ActiveModel model, boolean glowing);

    List<ItemDisplay> getModelDisplayEntities(ActiveModel model);
}
