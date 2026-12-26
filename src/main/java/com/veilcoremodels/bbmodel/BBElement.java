package com.veilcoremodels.bbmodel;

import java.util.HashMap;
import java.util.Map;

public class BBElement {

    private String uuid;
    private String name;
    private float[] from = {0, 0, 0};
    private float[] to = {0, 0, 0};
    private float[] rotation = {0, 0, 0};
    private float[] origin = {0, 0, 0};
    private float inflate = 0;
    private final Map<String, BBFace> faces = new HashMap<>();

    public String getUuid() { return uuid; }
    public void setUuid(String uuid) { this.uuid = uuid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public float[] getFrom() { return from; }
    public void setFrom(float[] from) { this.from = from; }

    public float[] getTo() { return to; }
    public void setTo(float[] to) { this.to = to; }

    public float[] getRotation() { return rotation; }
    public void setRotation(float[] rotation) { this.rotation = rotation; }

    public float[] getOrigin() { return origin; }
    public void setOrigin(float[] origin) { this.origin = origin; }

    public float getInflate() { return inflate; }
    public void setInflate(float inflate) { this.inflate = inflate; }

    public Map<String, BBFace> getFaces() { return faces; }
}
