package com.veilcoremodels.config;

import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

public class VeilCoreModelsConfig {

    private final JavaPlugin plugin;

    private String blueprintsDirectory;
    private Material baseItem;
    private int cmdStart;
    private int packFormat;
    private boolean packServerEnabled;
    private int packServerPort;
    private String externalAddress;
    private boolean requirePack;
    private String packPrompt;
    private int viewRange;
    private int interpolationTicks;
    private int maxModelsPerWorld;
    private int crossfadeTicks;

    public VeilCoreModelsConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.reloadConfig();
        var config = plugin.getConfig();

        blueprintsDirectory = config.getString("blueprints-directory", "blueprints");
        baseItem = Material.matchMaterial(config.getString("resource-pack.base-item", "LEATHER_HORSE_ARMOR"));
        if (baseItem == null) baseItem = Material.LEATHER_HORSE_ARMOR;
        cmdStart = config.getInt("resource-pack.cmd-start", 1000001);
        packFormat = config.getInt("resource-pack.pack-format", 46);
        packServerEnabled = config.getBoolean("resource-pack-server.enabled", true);
        packServerPort = config.getInt("resource-pack-server.port", 8163);
        externalAddress = config.getString("resource-pack-server.external-address", "http://localhost:8163");
        requirePack = config.getBoolean("require-pack", true);
        packPrompt = config.getString("pack-prompt", "&aVeilCore requires a resource pack for custom models.");
        viewRange = config.getInt("rendering.view-range", 64);
        interpolationTicks = config.getInt("rendering.interpolation-ticks", 2);
        maxModelsPerWorld = config.getInt("rendering.max-models-per-world", 100);
        crossfadeTicks = config.getInt("animation.crossfade-ticks", 5);
    }

    public String getBlueprintsDirectory() { return blueprintsDirectory; }
    public Material getBaseItem() { return baseItem; }
    public int getCmdStart() { return cmdStart; }
    public int getPackFormat() { return packFormat; }
    public boolean isPackServerEnabled() { return packServerEnabled; }
    public int getPackServerPort() { return packServerPort; }
    public String getExternalAddress() { return externalAddress; }
    public boolean isRequirePack() { return requirePack; }
    public String getPackPrompt() { return packPrompt; }
    public int getViewRange() { return viewRange; }
    public int getInterpolationTicks() { return interpolationTicks; }
    public int getMaxModelsPerWorld() { return maxModelsPerWorld; }
    public int getCrossfadeTicks() { return crossfadeTicks; }
}
