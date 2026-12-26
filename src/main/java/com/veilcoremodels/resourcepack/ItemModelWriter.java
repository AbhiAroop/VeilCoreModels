package com.veilcoremodels.resourcepack;

import com.google.gson.*;
import com.veilcoremodels.blueprint.Blueprint;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.*;
import java.util.logging.Logger;

public class ItemModelWriter {

    private final Logger logger;

    public ItemModelWriter(Logger logger) {
        this.logger = logger;
    }

    public void write(Collection<Blueprint> blueprints, File assetsDir) {
        for (Blueprint bp : blueprints) {
            bp.forEachBone(bone -> {
                if (bone.hasElements() && bone.getItemModelKey() != null
                        && !bone.getName().equalsIgnoreCase("hitbox")) {
                    File itemFile = new File(assetsDir, "veilcore/items/" + bone.getItemModelKey() + ".json");
                    itemFile.getParentFile().mkdirs();

                    String boneSafe = bone.getName().toLowerCase().replaceAll("[^a-z0-9_]", "_");
                    String modelRef = "minecraft:veilcore/" + bp.getId() + "/" + boneSafe;

                    JsonObject root = new JsonObject();
                    JsonObject model = new JsonObject();
                    model.addProperty("type", "minecraft:model");
                    model.addProperty("model", modelRef);

                    JsonArray tints = new JsonArray();
                    JsonObject tint = new JsonObject();
                    tint.addProperty("type", "minecraft:custom_model_data");
                    tint.addProperty("index", 0);
                    tint.addProperty("default", 16777215);
                    tints.add(tint);
                    model.add("tints", tints);

                    root.add("model", model);

                    try (Writer writer = new FileWriter(itemFile)) {
                        new GsonBuilder().create().toJson(root, writer);
                    } catch (IOException e) {
                        logger.warning("Failed to write item model for " + bone.getItemModelKey() + ": " + e.getMessage());
                    }
                }
            });
        }
    }
}
