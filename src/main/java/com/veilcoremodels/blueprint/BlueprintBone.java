package com.veilcoremodels.blueprint;

import com.veilcoremodels.bbmodel.BBElement;

import java.util.ArrayList;
import java.util.List;

public class BlueprintBone {

    private final String name;
    private final String uuid;
    private final float[] origin;
    private final float[] rotation;
    private final List<BBElement> elements;
    private final List<BlueprintBone> children = new ArrayList<>();
    private BlueprintBone parent;

    private int customModelData;
    private String itemModelKey;
    private float modelScale = 1.0f;

    public BlueprintBone(String name, String uuid, float[] origin, float[] rotation, List<BBElement> elements) {
        this.name = name;
        this.uuid = uuid;
        this.origin = origin;
        this.rotation = rotation;
        this.elements = elements;
    }

    public String getName() { return name; }
    public String getUuid() { return uuid; }
    public float[] getOrigin() { return origin; }
    public float[] getRotation() { return rotation; }
    public List<BBElement> getElements() { return elements; }
    public List<BlueprintBone> getChildren() { return children; }

    public BlueprintBone getParent() { return parent; }
    public void setParent(BlueprintBone parent) { this.parent = parent; }

    public int getCustomModelData() { return customModelData; }
    public void setCustomModelData(int customModelData) { this.customModelData = customModelData; }

    public String getItemModelKey() { return itemModelKey; }
    public void setItemModelKey(String itemModelKey) { this.itemModelKey = itemModelKey; }

    public float getModelScale() { return modelScale; }
    public void setModelScale(float modelScale) { this.modelScale = modelScale; }

    public boolean hasElements() { return !elements.isEmpty(); }
}
