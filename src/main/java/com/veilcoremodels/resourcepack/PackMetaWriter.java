package com.veilcoremodels.resourcepack;

import com.google.gson.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;

public class PackMetaWriter {

    public void write(File packDir, int packFormat) {
        JsonObject root = new JsonObject();
        JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", 13);
        pack.addProperty("description", "VeilCore Custom Models");

        JsonObject supportedFormats = new JsonObject();
        supportedFormats.addProperty("min_inclusive", 13);
        supportedFormats.addProperty("max_inclusive", 32767);
        pack.add("supported_formats", supportedFormats);

        root.add("pack", pack);

        File outFile = new File(packDir, "pack.mcmeta");
        try (Writer writer = new FileWriter(outFile)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write pack.mcmeta", e);
        }
    }
}
