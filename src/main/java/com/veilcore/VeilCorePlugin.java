package com.veilcore;

import com.veilcore.animation.AnimationManager;
import com.veilcore.api.VeilCoreAPI;
import com.veilcore.api.VeilCoreAPIImpl;
import com.veilcore.blueprint.BlueprintManager;
import com.veilcore.command.VeilCoreCommand;
import com.veilcore.config.VeilCoreConfig;
import com.veilcore.model.ModelManager;
import com.veilcore.resourcepack.ResourcePackGenerator;
import com.veilcore.resourcepack.server.ResourcePackEnforcer;
import com.veilcore.resourcepack.server.ResourcePackServer;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

public class VeilCorePlugin extends JavaPlugin {

    private static VeilCorePlugin instance;

    private VeilCoreConfig veilConfig;
    private BlueprintManager blueprintManager;
    private ResourcePackGenerator packGenerator;
    private ResourcePackServer packServer;
    private ResourcePackEnforcer packEnforcer;
    private ModelManager modelManager;
    private AnimationManager animationManager;
    private VeilCoreAPIImpl api;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        veilConfig = new VeilCoreConfig(this);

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

        api = new VeilCoreAPIImpl(this);
        getServer().getServicesManager().register(VeilCoreAPI.class, api, this, ServicePriority.Normal);

        new VeilCoreCommand(this).register();

        getLogger().info("VeilCore enabled! Loaded " + blueprintManager.getBlueprints().size() + " blueprints.");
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
        getLogger().info("VeilCore disabled.");
    }

    public void reload() {
        blueprintManager.loadAll();
        packGenerator.generate();
        if (packEnforcer != null) {
            packEnforcer.resendToAll();
        }
        getLogger().info("VeilCore reloaded! Loaded " + blueprintManager.getBlueprints().size() + " blueprints.");
    }

    public static VeilCorePlugin getInstance() {
        return instance;
    }

    public VeilCoreConfig getVeilConfig() { return veilConfig; }
    public BlueprintManager getBlueprintManager() { return blueprintManager; }
    public ResourcePackGenerator getPackGenerator() { return packGenerator; }
    public ResourcePackServer getPackServer() { return packServer; }
    public ModelManager getModelManager() { return modelManager; }
    public AnimationManager getAnimationManager() { return animationManager; }
    public VeilCoreAPIImpl getApi() { return api; }
}
