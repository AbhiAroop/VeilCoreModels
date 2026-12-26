package com.veilcoremodels.animation;

public class BoneTransform {

    private float[] position = {0, 0, 0};
    private float[] rotation = {0, 0, 0};
    private float[] scale = {1, 1, 1};

    public BoneTransform() {}

    public BoneTransform(float[] position, float[] rotation, float[] scale) {
        this.position = position;
        this.rotation = rotation;
        this.scale = scale;
    }

    public float[] getPosition() { return position; }
    public void setPosition(float[] position) { this.position = position; }

    public float[] getRotation() { return rotation; }
    public void setRotation(float[] rotation) { this.rotation = rotation; }

    public float[] getScale() { return scale; }
    public void setScale(float[] scale) { this.scale = scale; }

    public static BoneTransform lerp(BoneTransform a, BoneTransform b, float t) {
        BoneTransform result = new BoneTransform();
        for (int i = 0; i < 3; i++) {
            result.position[i] = a.position[i] + (b.position[i] - a.position[i]) * t;
            result.rotation[i] = a.rotation[i] + (b.rotation[i] - a.rotation[i]) * t;
            result.scale[i] = a.scale[i] + (b.scale[i] - a.scale[i]) * t;
        }
        return result;
    }
}
