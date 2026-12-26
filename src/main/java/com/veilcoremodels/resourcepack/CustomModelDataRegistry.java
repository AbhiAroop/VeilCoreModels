package com.veilcoremodels.resourcepack;

import com.google.gson.*;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class CustomModelDataRegistry {

    private final JavaPlugin plugin;
    private final Map<String, Integer> registry = new HashMap<>();
    private int nextCmd;

    public CustomModelDataRegistry(JavaPlugin plugin) {
        this.plugin = plugin;
        this.nextCmd = plugin.getConfig().getInt("resource-pack.cmd-start", 1000001);
        load();
    }

    public int getOrAssign(String modelId, String boneName) {
        String key = modelId + ":" + boneName;
        return registry.computeIfAbsent(key, k -> nextCmd++);
    }

    public Map<String, Integer> getAll() {
        return registry;
    }

    public void save() {
        File file = new File(plugin.getDataFolder(), "cmd_registry.json");
        JsonObject obj = new JsonObject();
        obj.addProperty("next_cmd", nextCmd);
        JsonObject entries = new JsonObject();
        for (Map.Entry<String, Integer> entry : registry.entrySet()) {
            entries.addProperty(entry.getKey(), entry.getValue());
        }
        obj.add("entries", entries);

        try (Writer writer = new FileWriter(file)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(obj, writer);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save CMD registry: " + e.getMessage());
        }
    }

    private void load() {
        File file = new File(plugin.getDataFolder(), "cmd_registry.json");
        if (!file.exists()) return;

        try (Reader reader = new FileReader(file)) {
            JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
            if (obj.has("next_cmd")) {
                nextCmd = obj.get("next_cmd").getAsInt();
            }
            if (obj.has("entries")) {
                JsonObject entries = obj.getAsJsonObject("entries");
                for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                    registry.put(entry.getKey(), entry.getValue().getAsInt());
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load CMD registry: " + e.getMessage());
        }
    }
}
