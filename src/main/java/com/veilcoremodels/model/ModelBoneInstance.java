package com.veilcoremodels.model;

import com.veilcoremodels.bbmodel.BBElement;
import com.veilcoremodels.blueprint.BlueprintBone;
import com.veilcoremodels.util.MathUtil;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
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
    private final Vector3f boundsMin = new Vector3f(Float.POSITIVE_INFINITY);
    private final Vector3f boundsMax = new Vector3f(Float.NEGATIVE_INFINITY);

    public ModelBoneInstance(BlueprintBone blueprint) {
        this.blueprint = blueprint;
        // Cache bounds in the same local coordinates as the item mesh. Only
        // the bone matrix changes during animation.
        for (BBElement cube : blueprint.getElements()) {
            if (cube.getFaces().isEmpty()) continue;
            includeCorner(cube.getFrom());
            includeCorner(cube.getTo());
        }
    }

    private void includeCorner(float[] xyz) {
        float[] pivot = blueprint.getOrigin();
        Vector3f corner = new Vector3f(xyz[0] - pivot[0], xyz[1] - pivot[1], pivot[2] - xyz[2]).div(16f);
        boundsMin.min(corner);
        boundsMax.max(corner);
    }

    Vector3f pivotPosition() {
        return worldMatrix.getTranslation(new Vector3f());
    }

    float topY() {
        if (boundsMin.x > boundsMax.x) return Float.NEGATIVE_INFINITY;
        // Project the local box onto world Y, including all animated parents.
        return worldMatrix.m31()
            + Math.max(worldMatrix.m01() * boundsMin.x, worldMatrix.m01() * boundsMax.x)
            + Math.max(worldMatrix.m11() * boundsMin.y, worldMatrix.m11() * boundsMax.y)
            + Math.max(worldMatrix.m21() * boundsMin.z, worldMatrix.m21() * boundsMax.z);
    }

    public void updateTransform(Matrix4f parentMatrix, org.bukkit.Location baseLocation, int interpolationTicks, boolean teleport) {
        float[] parentOrigin = (parent != null) ? parent.getBlueprint().getOrigin() : new float[]{0, 0, 0};
        float[] origin = blueprint.getOrigin();
        float[] restRot = blueprint.getRotation();

        float relX = (origin[0] - parentOrigin[0] + animPosition[0]) / 16f;
        float relY = (origin[1] - parentOrigin[1] + animPosition[1]) / 16f;
        // Match the Z reflection of the cubes, pivots and rotation axes in ModelJsonWriter.
        float relZ = -(origin[2] - parentOrigin[2] + animPosition[2]) / 16f;

        float combinedRotX = restRot[0] + animRotation[0];
        float combinedRotY = restRot[1] + animRotation[1];
        float combinedRotZ = restRot[2] + animRotation[2];

        Matrix4f localMatrix = new Matrix4f().identity();
        localMatrix.translate(relX, relY, relZ);
        // Blockbench composes bone rotations in ZYX order.
        if (combinedRotZ != 0) localMatrix.rotateZ((float) Math.toRadians(combinedRotZ));
        if (combinedRotY != 0) localMatrix.rotateY((float) Math.toRadians(-combinedRotY));
        if (combinedRotX != 0) localMatrix.rotateX((float) Math.toRadians(-combinedRotX));
        localMatrix.scale(animScale[0], animScale[1], animScale[2]);

        worldMatrix = new Matrix4f(parentMatrix).mul(localMatrix);

        if (entity != null && !entity.isDead()) {
            if (teleport) {
                entity.teleport(baseLocation);
            }

            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(interpolationTicks);
            entity.setTransformation(displayTransform());
        }

        for (ModelBoneInstance child : children) {
            child.updateTransform(worldMatrix, baseLocation, interpolationTicks, teleport);
        }
    }

    Transformation displayTransform() {
        // ItemDisplayRenderer turns the item 180 degrees AFTER the display transform,
        // even for NONE. Cancel that local turn without rotating child bone pivots.
        return new Transformation(
            MathUtil.extractTranslation(worldMatrix),
            worldMatrix.getUnnormalizedRotation(new Quaternionf()),
            // Restore the mesh's original dimensions after fitting it into the item JSON.
            worldMatrix.getScale(new Vector3f()).div(blueprint.getModelScale()),
            new Quaternionf(0, 1, 0, 0)
        );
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
