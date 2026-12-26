package com.veilcoremodels.blueprint;

import com.veilcoremodels.bbmodel.BBAnimation;
import com.veilcoremodels.bbmodel.BBTexture;

import java.nio.file.Path;
import java.util.*;

public class Blueprint {

    private final String id;
    private final List<BlueprintBone> rootBones = new ArrayList<>();
    private final Map<String, BlueprintBone> bonesByName = new HashMap<>();
    private final Map<String, BlueprintBone> bonesByUuid = new HashMap<>();
    private final List<BBTexture> textures = new ArrayList<>();
    private final Map<String, BBAnimation> animations = new HashMap<>();

    private int totalBones;
    private int totalElements;
    private int textureWidth = 16;
    private int textureHeight = 16;
    private Path sourcePath;

    public Blueprint(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public List<BlueprintBone> getRootBones() { return rootBones; }
    public Map<String, BlueprintBone> getBonesByName() { return bonesByName; }
    public Map<String, BlueprintBone> getBonesByUuid() { return bonesByUuid; }
    public List<BBTexture> getTextures() { return textures; }
    public Map<String, BBAnimation> getAnimations() { return animations; }

    public int getTotalBones() { return totalBones; }
    public void setTotalBones(int totalBones) { this.totalBones = totalBones; }

    public int getTotalElements() { return totalElements; }
    public void setTotalElements(int totalElements) { this.totalElements = totalElements; }

    public int getTextureWidth() { return textureWidth; }
    public void setTextureWidth(int textureWidth) { this.textureWidth = textureWidth; }
    public int getTextureHeight() { return textureHeight; }
    public void setTextureHeight(int textureHeight) { this.textureHeight = textureHeight; }

    public Path getSourcePath() { return sourcePath; }
    public void setSourcePath(Path sourcePath) { this.sourcePath = sourcePath; }

    public void registerBone(BlueprintBone bone) {
        bonesByName.put(bone.getName(), bone);
        bonesByUuid.put(bone.getUuid(), bone);
    }

    public BlueprintBone findBone(String name) {
        for (Map.Entry<String, BlueprintBone> entry : bonesByName.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) return entry.getValue();
        }
        return null;
    }

    public Collection<BlueprintBone> getAllBones() {
        return bonesByName.values();
    }

    public void forEachBone(java.util.function.Consumer<BlueprintBone> action) {
        for (BlueprintBone root : rootBones) {
            forEachBoneRecursive(root, action);
        }
    }

    private void forEachBoneRecursive(BlueprintBone bone, java.util.function.Consumer<BlueprintBone> action) {
        action.accept(bone);
        for (BlueprintBone child : bone.getChildren()) {
            forEachBoneRecursive(child, action);
        }
    }
}
