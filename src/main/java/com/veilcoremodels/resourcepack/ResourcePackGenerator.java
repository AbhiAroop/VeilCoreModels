package com.veilcoremodels.resourcepack;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.blueprint.Blueprint;

import java.io.File;
import java.util.logging.Level;

public class ResourcePackGenerator {

    private final VeilCoreModelsPlugin plugin;
    private final TextureExtractor textureExtractor;
    private final ModelJsonWriter modelJsonWriter;
    private final ItemModelWriter itemModelWriter;
    private final PackMetaWriter packMetaWriter;
    private final ResourcePackZipper zipper;

    private byte[] packHash;
    private File packZipFile;

    public ResourcePackGenerator(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
        this.textureExtractor = new TextureExtractor(plugin.getLogger());
        this.modelJsonWriter = new ModelJsonWriter(plugin.getLogger());
        this.itemModelWriter = new ItemModelWriter(plugin.getLogger());
        this.packMetaWriter = new PackMetaWriter();
        this.zipper = new ResourcePackZipper();
    }

    public void generate() {
        try {
            File packDir = new File(plugin.getDataFolder(), "generated-pack");
            deleteRecursive(packDir);
            packDir.mkdirs();

            File assetsDir = new File(packDir, "assets/minecraft");
            File modelsDir = new File(assetsDir, "models");
            File texturesDir = new File(assetsDir, "textures");

            packMetaWriter.write(packDir, plugin.getVeilConfig().getPackFormat());

            var blueprints = plugin.getBlueprintManager().getBlueprints();

            for (Blueprint bp : blueprints.values()) {
                File modelSubDir = new File(modelsDir, "veilcore/" + bp.getId());
                File textureSubDir = new File(texturesDir, "veilcore/" + bp.getId());

                textureExtractor.extract(bp.getTextures(), bp.getId(), textureSubDir, bp.getSourcePath());

                bp.forEachBone(bone -> {
                    if (bone.hasElements()) {
                        modelJsonWriter.write(bone, bp.getId(), bp.getTextures(), modelSubDir,
                            bp.getTextureWidth(), bp.getTextureHeight());
                    }
                });
            }

            File packAssetsDir = new File(packDir, "assets");
            itemModelWriter.write(blueprints.values(), packAssetsDir);

            writeAtlas(assetsDir);

            plugin.getBlueprintManager().getCmdRegistry().save();

            packZipFile = new File(plugin.getDataFolder(), "veilcore-pack.zip");
            packHash = zipper.zipAndHash(packDir, packZipFile);

            plugin.getLogger().info("Resource pack generated: " + packZipFile.getName()
                + " (SHA-1: " + ResourcePackZipper.bytesToHex(packHash) + ")");

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to generate resource pack", e);
        }
    }

    private void writeAtlas(File assetsDir) {
        File atlasDir = new File(assetsDir, "atlases");
        atlasDir.mkdirs();
        File atlasFile = new File(atlasDir, "blocks.json");
        String atlas = """
            {
              "sources": [
                {
                  "type": "directory",
                  "source": "veilcore",
                  "prefix": "veilcore/"
                }
              ]
            }
            """;
        try (java.io.FileWriter writer = new java.io.FileWriter(atlasFile)) {
            writer.write(atlas);
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Failed to write atlas: " + e.getMessage());
        }
    }

    private void deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        file.delete();
    }

    public byte[] getPackHash() { return packHash; }
    public File getPackZipFile() { return packZipFile; }
}
