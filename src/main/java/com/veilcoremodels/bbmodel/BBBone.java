package com.veilcoremodels.bbmodel;

import java.util.ArrayList;
import java.util.List;

public class BBBone {

    private String name;
    private String uuid;
    private float[] origin = {0, 0, 0};
    private float[] rotation = {0, 0, 0};
    private boolean visible = true;

    private final List<String> elementUuids = new ArrayList<>();
    private final List<BBBone> children = new ArrayList<>();
    private BBBone parent;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUuid() { return uuid; }
    public void setUuid(String uuid) { this.uuid = uuid; }

    public float[] getOrigin() { return origin; }
    public void setOrigin(float[] origin) { this.origin = origin; }

    public float[] getRotation() { return rotation; }
    public void setRotation(float[] rotation) { this.rotation = rotation; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public List<String> getElementUuids() { return elementUuids; }
    public List<BBBone> getChildren() { return children; }

    public BBBone getParent() { return parent; }
    public void setParent(BBBone parent) { this.parent = parent; }
}
