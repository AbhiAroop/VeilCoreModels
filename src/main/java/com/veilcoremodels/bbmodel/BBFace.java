package com.veilcoremodels.bbmodel;

public class BBFace {

    private float[] uv = {0, 0, 16, 16};
    private int textureIndex = -1;
    private int rotation = 0;

    public float[] getUv() { return uv; }
    public void setUv(float[] uv) { this.uv = uv; }

    public int getTextureIndex() { return textureIndex; }
    public void setTextureIndex(int textureIndex) { this.textureIndex = textureIndex; }

    public int getRotation() { return rotation; }
    public void setRotation(int rotation) { this.rotation = rotation; }
}
