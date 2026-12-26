package com.veilcoremodels.blueprint;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.bbmodel.*;
import com.veilcoremodels.resourcepack.CustomModelDataRegistry;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;

public class BlueprintManager {

    private final VeilCoreModelsPlugin plugin;
    private final BBModelParser parser;
    private final CustomModelDataRegistry cmdRegistry;
    private final Map<String, Blueprint> blueprints = new LinkedHashMap<>();

    public BlueprintManager(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
        this.parser = new BBModelParser(plugin.getLogger());
        this.cmdRegistry = new CustomModelDataRegistry(plugin);
    }

    public void loadAll() {
        blueprints.clear();
        File dir = new File(plugin.getDataFolder(), plugin.getVeilConfig().getBlueprintsDirectory());
        if (!dir.exists()) {
            dir.mkdirs();
            return;
        }

        loadDirectory(dir);
        plugin.getLogger().info("Loaded " + blueprints.size() + " blueprints.");
    }

    private void loadDirectory(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                loadDirectory(file);
            } else if (file.getName().endsWith(".bbmodel")) {
                loadFile(file.toPath());
            }
        }
    }

    private void loadFile(Path path) {
        try {
            BBModel model = parser.parse(path);
            Blueprint blueprint = compile(model);
            blueprints.put(blueprint.getId(), blueprint);

            plugin.getLogger().info("  Loaded: " + blueprint.getId()
                + " (" + blueprint.getTotalBones() + " bones, "
                + blueprint.getTotalElements() + " elements, "
                + blueprint.getAnimations().size() + " animations)");
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to load: " + path.getFileName(), e);
        }
    }

    private Blueprint compile(BBModel model) {
        String id = model.getName().toLowerCase().replaceAll("[^a-z0-9_]", "_");
        Blueprint blueprint = new Blueprint(id);
        blueprint.setSourcePath(model.getSourcePath());
        blueprint.getTextures().addAll(model.getTextures());

        int boneCount = 0;
        int elementCount = 0;

        for (BBBone bbBone : model.getBones()) {
            BlueprintBone bone = compileBone(bbBone, model, blueprint, null);
            blueprint.getRootBones().add(bone);
            boneCount += countBones(bone);
            elementCount += countElements(bone);
        }

        blueprint.setTotalBones(boneCount);
        blueprint.setTotalElements(elementCount);
        blueprint.setTextureWidth(model.getResolutionWidth());
        blueprint.setTextureHeight(model.getResolutionHeight());

        for (BBAnimation anim : model.getAnimations()) {
            blueprint.getAnimations().put(anim.getName(), anim);
        }

        return blueprint;
    }

    private BlueprintBone compileBone(BBBone bbBone, BBModel model, Blueprint blueprint, BlueprintBone parent) {
        List<BBElement> elements = new ArrayList<>();
        for (String uuid : bbBone.getElementUuids()) {
            BBElement el = model.getElements().get(uuid);
            if (el != null) elements.add(el);
        }

        BlueprintBone bone = new BlueprintBone(
            bbBone.getName(), bbBone.getUuid(),
            bbBone.getOrigin(), bbBone.getRotation(),
            elements
        );
        bone.setParent(parent);

        boolean isHitbox = bone.getName().equalsIgnoreCase("hitbox");
        if (bone.hasElements() && !isHitbox) {
            int cmd = cmdRegistry.getOrAssign(blueprint.getId(), bone.getName());
            bone.setCustomModelData(cmd);

            String boneSafe = bone.getName().toLowerCase().replaceAll("[^a-z0-9_]", "_");
            bone.setItemModelKey(blueprint.getId() + "/" + boneSafe);

            float scale = calculateRequiredScale(elements, bbBone.getOrigin());
            bone.setModelScale(scale);
        }

        blueprint.registerBone(bone);

        for (BBBone childBb : bbBone.getChildren()) {
            BlueprintBone childBone = compileBone(childBb, model, blueprint, bone);
            bone.getChildren().add(childBone);
        }

        return bone;
    }

    private float calculateRequiredScale(List<BBElement> elements, float[] boneOrigin) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        for (BBElement el : elements) {
            float[] from = el.getFrom();
            float[] to = el.getTo();

            float lx = from[0] - boneOrigin[0];
            float ly = from[1] - boneOrigin[1];
            float lz = from[2] - boneOrigin[2];
            float hx = to[0] - boneOrigin[0];
            float hy = to[1] - boneOrigin[1];
            float hz = to[2] - boneOrigin[2];

            minX = Math.min(minX, Math.min(lx, hx));
            minY = Math.min(minY, Math.min(ly, hy));
            minZ = Math.min(minZ, Math.min(lz, hz));
            maxX = Math.max(maxX, Math.max(lx, hx));
            maxY = Math.max(maxY, Math.max(ly, hy));
            maxZ = Math.max(maxZ, Math.max(lz, hz));
        }

        float sizeX = maxX - minX;
        float sizeY = maxY - minY;
        float sizeZ = maxZ - minZ;

        float maxDim = Math.max(sizeX, Math.max(sizeY, sizeZ));
        if (maxDim <= 48) return 1.0f;

        return 48.0f / maxDim;
    }

    private int countBones(BlueprintBone bone) {
        int count = 1;
        for (BlueprintBone child : bone.getChildren()) {
            count += countBones(child);
        }
        return count;
    }

    private int countElements(BlueprintBone bone) {
        int count = bone.getElements().size();
        for (BlueprintBone child : bone.getChildren()) {
            count += countElements(child);
        }
        return count;
    }

    public Map<String, Blueprint> getBlueprints() { return blueprints; }
    public Blueprint getBlueprint(String id) { return blueprints.get(id); }
    public CustomModelDataRegistry getCmdRegistry() { return cmdRegistry; }
}
