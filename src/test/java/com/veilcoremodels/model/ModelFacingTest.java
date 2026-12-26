package com.veilcoremodels.model;

import com.veilcoremodels.bbmodel.BBModel;
import com.veilcoremodels.bbmodel.BBModelParser;
import com.veilcoremodels.blueprint.Blueprint;
import com.veilcoremodels.blueprint.BlueprintBone;
import org.bukkit.Location;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.Assert.*;

public class ModelFacingTest {
    private static final float EPS = 0.0001f;
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void targetAndRenderedFaceAgreeAtEveryCompassPoint() {
        Location carrier = new Location(null, 10, 20, 30, 123, -47);
        ActiveModel model = new ActiveModel("test", new Blueprint("test"), carrier);
        assertEquals(123, model.getYaw(), EPS);
        assertEquals(0, model.displayOrigin().getYaw(), EPS);
        assertEquals(0, model.displayOrigin().getPitch(), EPS);
        assertEquals(123, carrier.getYaw(), EPS);

        ModelBoneInstance head = bone("head", 0, 43, -3, null);
        ModelBoneInstance jaw = bone("jaw", 0, 44, -5, head);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                Location target = carrier.clone().add(x, 7, z);
                model.setYaw(ModelAttachment.yawTowards(carrier, target, model.getYaw()));
                head.updateTransform(model.rootTransform(), model.displayOrigin(), 0, false);
                Vector3f forward = new Vector3f(x, 0, z).normalize();
                Transformation transform = jaw.displayTransform();
                assertEquals(5f / 16, transform.getTranslation().dot(forward), EPS);

                // The client applies its own half-turn to each item after the server transform.
                Vector3f face = new Vector3f(0, 0, 1).rotateY((float) Math.PI)
                    .rotate(transform.getRightRotation()).rotate(transform.getLeftRotation());
                assertEquals(1f, face.dot(forward), EPS);
            }
        }
    }

    @Test
    public void turnsTakeShortestPathAndOverlappingTargetsKeepHeading() {
        assertEquals(-179, ModelAttachment.turnTowards(179, -179), EPS);
        assertEquals(179, ModelAttachment.turnTowards(-179, 179), EPS);
        assertEquals(25, ModelAttachment.turnTowards(0, 120), EPS);
        Location from = new Location(null, 3, 2, -5);
        assertEquals(80, ModelAttachment.yawTowards(from, from.clone().add(0, 5, 0), 80), EPS);
    }

    @Test
    public void legacySlamExtendsFistInFrontOfBody() throws IOException {
        // Cinder Colossus at 1.05s with the unrotated chest omitted.
        BBModel data = parsePose("4.10");
        assertTrue(data.getElements().isEmpty());
        ModelBoneInstance body = bone("body", 0, 20, 0, null);
        ModelBoneInstance arm = bone("arm", -12, 40, 1, body);
        ModelBoneInstance forearm = bone("forearm", -15, 29, 1, arm);
        ModelBoneInstance fist = bone("fist", -16, 17, 1, forearm);
        for (ModelBoneInstance bone : List.of(body, arm, forearm)) {
            var track = data.getAnimations().getFirst().getAnimators().get(bone.getBlueprint().getName());
            bone.setAnimRotation(track.getRotationKeyframes().getFirst().getValues());
        }
        body.setAnimPosition(new float[]{0, -4, 0});
        body.updateTransform(new org.joml.Matrix4f(), null, 0, false);
        Vector3f pos = fist.displayTransform().getTranslation();
        assertEquals(-1.0331f, pos.x, EPS);
        assertEquals(0.8843f, pos.y, EPS);
        assertEquals(1.5811f, pos.z, EPS);
    }

    @Test
    public void modernKeyframesAlreadyUseRestPoseAxes() throws IOException {
        var body = parsePose("5.0").getAnimations().getFirst().getAnimators().get("body");
        assertEquals(38, body.getRotationKeyframes().getFirst().getValues()[0], EPS);
    }

    private BBModel parsePose(String version) throws IOException {
        Path path = temp.newFile("pose.bbmodel").toPath();
        Files.writeString(path, """
            {"meta":{"format_version":"%s"},"elements":[{"type":"locator","name":"mouth"}],
             "animations":[{"animators":{
               "body":{"keyframes":[{"data_points":[{"x":38}]}]},
               "arm":{"keyframes":[{"data_points":[{"x":-70,"z":-5}]}]},
               "forearm":{"keyframes":[{"data_points":[{"x":-8}]}]}
             }}]}
            """.formatted(version));
        return new BBModelParser(Logger.getAnonymousLogger()).parse(path);
    }

    private ModelBoneInstance bone(String name, float x, float y, float z, ModelBoneInstance parent) {
        ModelBoneInstance bone = new ModelBoneInstance(
            new BlueprintBone(name, name, new float[]{x, y, z}, new float[3], List.of()));
        if (parent != null) {
            bone.setParent(parent);
            parent.getChildren().add(bone);
        }
        return bone;
    }
}
