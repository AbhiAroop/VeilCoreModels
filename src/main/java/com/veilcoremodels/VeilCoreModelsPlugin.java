package com.veilcoremodels;

import com.veilcoremodels.animation.AnimationManager;
import com.veilcoremodels.api.VeilCoreModelsAPI;
import com.veilcoremodels.api.VeilCoreModelsAPIImpl;
import com.veilcoremodels.blueprint.BlueprintManager;
import com.veilcoremodels.command.VeilCoreModelsCommand;
import com.veilcoremodels.config.VeilCoreModelsConfig;
import com.veilcoremodels.model.ModelManager;
import com.veilcoremodels.resourcepack.ResourcePackGenerator;
import com.veilcoremodels.resourcepack.server.ResourcePackEnforcer;
import com.veilcoremodels.resourcepack.server.ResourcePackServer;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

public class VeilCoreModelsPlugin extends JavaPlugin {

    private static VeilCoreModelsPlugin instance;

    private VeilCoreModelsConfig veilConfig;
    private BlueprintManager blueprintManager;
    private ResourcePackGenerator packGenerator;
    private ResourcePackServer packServer;
    private ResourcePackEnforcer packEnforcer;
    private ModelManager modelManager;
    private AnimationManager animationManager;
    private VeilCoreModelsAPIImpl api;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        veilConfig = new VeilCoreModelsConfig(this);

        File blueprintsDir = new File(getDataFolder(), veilConfig.getBlueprintsDirectory());
        if (!blueprintsDir.exists()) {
            blueprintsDir.mkdirs();
        }

        blueprintManager = new BlueprintManager(this);
        blueprintManager.loadAll();

        packGenerator = new ResourcePackGenerator(this);
        packGenerator.generate();

        if (veilConfig.isPackServerEnabled()) {
            packServer = new ResourcePackServer(this);
            packServer.start();
        }

        packEnforcer = new ResourcePackEnforcer(this);
        getServer().getPluginManager().registerEvents(packEnforcer, this);

        modelManager = new ModelManager(this);
        animationManager = new AnimationManager(this);
        animationManager.start();

        api = new VeilCoreModelsAPIImpl(this);
        getServer().getServicesManager().register(VeilCoreModelsAPI.class, api, this, ServicePriority.Normal);

        new VeilCoreModelsCommand(this).register();

        getLogger().info("VeilCoreModels enabled! Loaded " + blueprintManager.getBlueprints().size() + " blueprints.");
    }

    @Override
    public void onDisable() {
        if (animationManager != null) {
            animationManager.stop();
        }
        if (modelManager != null) {
            modelManager.removeAll();
        }
        if (packServer != null) {
            packServer.stop();
        }
        getLogger().info("VeilCoreModels disabled.");
    }

    public void reload() {
        blueprintManager.loadAll();
        packGenerator.generate();
        if (packEnforcer != null) {
            packEnforcer.resendToAll();
        }
        getLogger().info("VeilCoreModels reloaded! Loaded " + blueprintManager.getBlueprints().size() + " blueprints.");
    }

    public static VeilCoreModelsPlugin getInstance() {
        return instance;
    }

    public VeilCoreModelsConfig getVeilConfig() { return veilConfig; }
    public BlueprintManager getBlueprintManager() { return blueprintManager; }
    public ResourcePackGenerator getPackGenerator() { return packGenerator; }
    public ResourcePackServer getPackServer() { return packServer; }
    public ModelManager getModelManager() { return modelManager; }
    public AnimationManager getAnimationManager() { return animationManager; }
    public VeilCoreModelsAPIImpl getApi() { return api; }
}
