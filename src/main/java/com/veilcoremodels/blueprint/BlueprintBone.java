package com.veilcoremodels.blueprint;

import com.veilcoremodels.bbmodel.BBElement;

import java.util.ArrayList;
import java.util.List;

public class BlueprintBone {
    // Minecraft permits model coordinates from -16 to 32. Items are centered at 8.
    private static final float MAX_COORDINATE_FROM_PIVOT = 24f;

    private final String name;
    private final String uuid;
    private final float[] origin;
    private final float[] rotation;
    private final List<BBElement> elements;
    private final List<BlueprintBone> children = new ArrayList<>();
    private BlueprintBone parent;

    private int customModelData;
    private String itemModelKey;
    private final float modelScale;

    public BlueprintBone(String name, String uuid, float[] origin, float[] rotation, List<BBElement> elements) {
        this.name = name;
        this.uuid = uuid;
        this.origin = origin;
        this.rotation = rotation;
        this.elements = elements;
        this.modelScale = calculateModelScale();
    }

    private float calculateModelScale() {
        float maxOffset = MAX_COORDINATE_FROM_PIVOT;
        for (BBElement element : elements) {
            if (element.getFaces().isEmpty()) continue;
            for (int axis = 0; axis < 3; axis++) {
                maxOffset = Math.max(maxOffset, Math.abs(element.getFrom()[axis] - origin[axis]));
                maxOffset = Math.max(maxOffset, Math.abs(element.getTo()[axis] - origin[axis]));
            }
        }
        if (maxOffset == MAX_COORDINATE_FROM_PIVOT) return 1f;
        // Round inward so writing a float never pushes an endpoint outside Minecraft's bounds.
        return Math.nextDown(MAX_COORDINATE_FROM_PIVOT / maxOffset);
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

    public boolean hasElements() { return !elements.isEmpty(); }
}
