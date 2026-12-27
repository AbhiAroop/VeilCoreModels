package com.veilcoremodels.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.veilcoremodels.bbmodel.BBElement;
import com.veilcoremodels.bbmodel.BBFace;
import com.veilcoremodels.bbmodel.BBModelParser;
import com.veilcoremodels.blueprint.BlueprintBone;
import com.veilcoremodels.resourcepack.ModelJsonWriter;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.Assert.*;

public class ModelGeometryTest {
    private static final float EPSILON = 0.0001f;
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void fitsOffCenterChestWithoutChangingRenderedShapeOrChildPivots() throws Exception {
        BBElement chest = new BBElement();
        chest.setFrom(new float[]{-26, 118, -9});
        chest.setTo(new float[]{26, 126, 20});
        BBFace front = new BBFace();
        front.setTextureIndex(0);
        chest.getFaces().put("north", front);
        BlueprintBone blueprint = new BlueprintBone("chest", "chest", new float[]{0, 85, 0}, new float[3], List.of(chest));

        var pack = temp.newFolder();
        new ModelJsonWriter(Logger.getAnonymousLogger()).write(blueprint, "test", List.of(), pack, 16, 16);
        JsonObject encoded = JsonParser.parseString(Files.readString(pack.toPath().resolve("chest.json")))
                .getAsJsonObject().getAsJsonArray("elements").get(0).getAsJsonObject();
        Vector3f from = vector(encoded, "from");
        Vector3f to = vector(encoded, "to");
        for (int axis = 0; axis < 3; axis++) {
            assertTrue(from.get(axis) >= -16);
            assertTrue(to.get(axis) <= 32);
            assertTrue(from.get(axis) < to.get(axis));
        }

        ModelBoneInstance body = new ModelBoneInstance(blueprint);
        ModelBoneInstance head = new ModelBoneInstance(new BlueprintBone("head", "head",
                new float[]{0, 128, -5}, new float[3], List.of()));
        head.setParent(body);
        body.getChildren().add(head);
        Matrix4f yaw = new Matrix4f().rotateY((float) Math.PI / 2);
        body.updateTransform(yaw, null, 0, false);

        Transformation display = body.displayTransform();
        Vector3f dimensions = to.sub(from).div(16f).mul(display.getScale());
        assertEquals(52 / 16f, dimensions.x, EPSILON);
        assertEquals(8 / 16f, dimensions.y, EPSILON);
        assertEquals(29 / 16f, dimensions.z, EPSILON);

        Vector3f topCorner = vector(encoded, "to").sub(8, 8, 8).div(16f).rotateY((float) Math.PI)
                .rotate(display.getRightRotation()).mul(display.getScale())
                .rotate(display.getLeftRotation()).add(display.getTranslation());
        Vector3f expected = yaw.transformPosition(new Vector3f(26, 126, 9).div(16f));
        assertEquals(expected.x, topCorner.x, EPSILON);
        assertEquals(expected.y, topCorner.y, EPSILON);
        assertEquals(expected.z, topCorner.z, EPSILON);
        assertEquals(128 / 16f, head.pivotPosition().y, EPSILON);
        assertEquals(5 / 16f, head.pivotPosition().x, EPSILON);
    }

    @Test
    public void preservesTexturedFacesAndSkipsUntexturedOnes() throws Exception {
        var path = temp.newFile("faces.bbmodel").toPath();
        Files.writeString(path, """
            {"textures":[{"name":"base.png"},{"name":"glow.png"}],"elements":[{
              "uuid":"cube","faces":{
                "north":{"texture":0},"south":{"texture":"#1"},
                "east":{"texture":null},"west":{"texture":-1},
                "up":{"texture":6},"down":{}
              }
            }]}
            """);
        var model = new BBModelParser(Logger.getAnonymousLogger()).parse(path);
        var faces = model.getElements().get("cube").getFaces();

        assertEquals(Set.of("north", "south"), faces.keySet());
        assertEquals(0, faces.get("north").getTextureIndex());
        assertEquals(1, faces.get("south").getTextureIndex());
    }

    private Vector3f vector(JsonObject object, String name) {
        var values = object.getAsJsonArray(name);
        return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
    }
}
