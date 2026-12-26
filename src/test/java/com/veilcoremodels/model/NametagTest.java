package com.veilcoremodels.model;

import com.veilcoremodels.bbmodel.BBElement;
import com.veilcoremodels.bbmodel.BBFace;
import com.veilcoremodels.blueprint.BlueprintBone;
import org.joml.Matrix4f;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class NametagTest {
    @Test
    public void topFollowsParentRotationAndAnimatedTranslation() {
        BBElement cube = new BBElement();
        cube.setFrom(new float[]{-2, 16, -8});
        cube.setTo(new float[]{2, 24, 0});
        cube.getFaces().put("north", new BBFace());
        ModelBoneInstance bone = new ModelBoneInstance(new BlueprintBone(
            "head", "head", new float[]{0, 16, 0}, new float[3], List.of(cube)));
        bone.updateTransform(new Matrix4f(), null, 0, false);
        assertEquals(1.5f, bone.topY(), 0.0001f);

        bone.setAnimPosition(new float[]{0, 8, 0});
        bone.updateTransform(new Matrix4f().translation(0, 2, 0), null, 0, false);
        assertEquals(3.5f, bone.pivotPosition().y, 0.0001f);
        assertEquals(4f, bone.topY(), 0.0001f);

        bone.updateTransform(new Matrix4f().rotateX((float) -Math.PI / 2), null, 0, false);
        assertEquals(0.5f, bone.topY(), 0.0001f);
    }
}
