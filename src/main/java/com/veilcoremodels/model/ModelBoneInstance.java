package com.veilcoremodels.model;

import com.veilcoremodels.blueprint.BlueprintBone;
import com.veilcoremodels.util.MathUtil;
import org.bukkit.entity.ItemDisplay;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class ModelBoneInstance {

    private final BlueprintBone blueprint;
    private ItemDisplay entity;
    private final List<ModelBoneInstance> children = new ArrayList<>();
    private ModelBoneInstance parent;

    private float[] animPosition = {0, 0, 0};
    private float[] animRotation = {0, 0, 0};
    private float[] animScale = {1, 1, 1};

    private Matrix4f worldMatrix = new Matrix4f();

    public ModelBoneInstance(BlueprintBone blueprint) {
        this.blueprint = blueprint;
    }

    public void updateTransform(Matrix4f parentMatrix, org.bukkit.Location baseLocation, int interpolationTicks, boolean teleport) {
        float[] parentOrigin = (parent != null) ? parent.getBlueprint().getOrigin() : new float[]{0, 0, 0};
        float[] origin = blueprint.getOrigin();
        float[] restRot = blueprint.getRotation();

        float relX = (origin[0] - parentOrigin[0] + animPosition[0]) / 16f;
        float relY = (origin[1] - parentOrigin[1] + animPosition[1]) / 16f;
        float relZ = (origin[2] - parentOrigin[2] + animPosition[2]) / 16f;

        float combinedRotX = restRot[0] + animRotation[0];
        float combinedRotY = restRot[1] + animRotation[1];
        float combinedRotZ = restRot[2] + animRotation[2];

        Matrix4f localMatrix = new Matrix4f().identity();
        localMatrix.translate(relX, relY, relZ);
        if (combinedRotY != 0) localMatrix.rotateY((float) Math.toRadians(-combinedRotY));
        if (combinedRotX != 0) localMatrix.rotateX((float) Math.toRadians(-combinedRotX));
        if (combinedRotZ != 0) localMatrix.rotateZ((float) Math.toRadians(combinedRotZ));
        localMatrix.scale(animScale[0], animScale[1], animScale[2]);

        worldMatrix = new Matrix4f(parentMatrix).mul(localMatrix);

        if (entity != null && !entity.isDead()) {
            if (teleport) {
                entity.teleport(baseLocation);
            }

            Vector3f pos = MathUtil.extractTranslation(worldMatrix);

            Quaternionf rotation = new Quaternionf();
            worldMatrix.getNormalizedRotation(rotation);

            Vector3f scale = new Vector3f();
            worldMatrix.getScale(scale);

            float boneScale = blueprint.getModelScale();
            scale.mul(boneScale);

            org.bukkit.util.Transformation transform = new org.bukkit.util.Transformation(
                pos,
                rotation,
                scale,
                new Quaternionf()
            );

            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(interpolationTicks);
            entity.setTransformation(transform);
        }

        for (ModelBoneInstance child : children) {
            child.updateTransform(worldMatrix, baseLocation, interpolationTicks, teleport);
        }
    }

    public BlueprintBone getBlueprint() { return blueprint; }
    public ItemDisplay getEntity() { return entity; }
    public void setEntity(ItemDisplay entity) { this.entity = entity; }
    public List<ModelBoneInstance> getChildren() { return children; }
    public ModelBoneInstance getParent() { return parent; }
    public void setParent(ModelBoneInstance parent) { this.parent = parent; }

    public float[] getAnimPosition() { return animPosition; }
    public void setAnimPosition(float[] animPosition) { this.animPosition = animPosition; }
    public float[] getAnimRotation() { return animRotation; }
    public void setAnimRotation(float[] animRotation) { this.animRotation = animRotation; }
    public float[] getAnimScale() { return animScale; }
    public void setAnimScale(float[] animScale) { this.animScale = animScale; }

    public void resetAnimation() {
        animPosition = new float[]{0, 0, 0};
        animRotation = new float[]{0, 0, 0};
        animScale = new float[]{1, 1, 1};
    }

    public void destroy() {
        if (entity != null && !entity.isDead()) {
            entity.remove();
        }
        for (ModelBoneInstance child : children) {
            child.destroy();
        }
    }
}
