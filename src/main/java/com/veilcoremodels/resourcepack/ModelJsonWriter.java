package com.veilcoremodels.resourcepack;

import com.google.gson.*;
import com.veilcoremodels.bbmodel.BBElement;
import com.veilcoremodels.bbmodel.BBFace;
import com.veilcoremodels.bbmodel.BBTexture;
import com.veilcoremodels.blueprint.BlueprintBone;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class ModelJsonWriter {

    private static final float MC_MIN = -16f;
    private static final float MC_MAX = 32f;

    private final Logger logger;

    public ModelJsonWriter(Logger logger) {
        this.logger = logger;
    }

    public void write(BlueprintBone bone, String modelId, List<BBTexture> textures, File modelDir,
                      int textureWidth, int textureHeight) {
        if (!bone.hasElements()) return;
        if (bone.getName().equalsIgnoreCase("hitbox")) return;
        modelDir.mkdirs();

        JsonObject model = new JsonObject();

        JsonObject texturesObj = new JsonObject();
        for (int i = 0; i < textures.size(); i++) {
            String texName = TextureExtractor.sanitizeName(textures.get(i).getName());
            texturesObj.addProperty(String.valueOf(i), "veilcore/" + modelId + "/" + texName);
        }
        if (textures.isEmpty()) {
            texturesObj.addProperty("0", "veilcore/" + modelId + "/texture");
        }
        texturesObj.addProperty("particle", "#0");
        model.add("textures", texturesObj);

        JsonArray elementsArr = new JsonArray();
        float scale = bone.getModelScale();

        for (BBElement el : bone.getElements()) {
            if (el.getFaces().isEmpty()) continue;
            JsonObject element = convertElement(el, bone.getOrigin(), scale);
            if (element != null) {
                elementsArr.add(element);
            }
        }
        model.add("elements", elementsArr);

        JsonObject display = new JsonObject();
        JsonObject head = new JsonObject();
        head.add("rotation", createJsonArray(0, 0, 0));
        display.add("head", head);
        JsonObject fpRight = new JsonObject();
        fpRight.add("rotation", createJsonArray(0, 0, 0));
        display.add("firstperson_righthand", fpRight);
        JsonObject tpLeft = new JsonObject();
        tpLeft.add("rotation", createJsonArray(0, 0, 0));
        display.add("thirdperson_lefthand", tpLeft);
        JsonObject fpLeft = new JsonObject();
        fpLeft.add("rotation", createJsonArray(0, 0, 0));
        display.add("firstperson_lefthand", fpLeft);
        JsonObject fixed = new JsonObject();
        fixed.add("rotation", createJsonArray(0, 0, 0));
        display.add("fixed", fixed);
        JsonObject ground = new JsonObject();
        ground.add("rotation", createJsonArray(0, 0, 0));
        display.add("ground", ground);
        JsonObject tpRight = new JsonObject();
        tpRight.add("rotation", createJsonArray(0, 0, 0));
        display.add("thirdperson_righthand", tpRight);
        JsonObject gui = new JsonObject();
        gui.add("rotation", createJsonArray(-150, -45, 180));
        display.add("gui", gui);
        model.add("display", display);

        File outFile = new File(modelDir, bone.getName().toLowerCase().replaceAll("[^a-z0-9_]", "_") + ".json");
        try (Writer writer = new FileWriter(outFile)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(model, writer);
        } catch (IOException e) {
            logger.warning("Failed to write model " + bone.getName() + ": " + e.getMessage());
        }
    }

    private JsonObject convertElement(BBElement el, float[] boneOrigin, float scale) {
        JsonObject obj = new JsonObject();

        float fromX = (el.getFrom()[0] - boneOrigin[0]) * scale + 8;
        float fromY = (el.getFrom()[1] - boneOrigin[1]) * scale + 8;
        float fromZ = -(el.getFrom()[2] - boneOrigin[2]) * scale + 8;
        float toX = (el.getTo()[0] - boneOrigin[0]) * scale + 8;
        float toY = (el.getTo()[1] - boneOrigin[1]) * scale + 8;
        float toZ = -(el.getTo()[2] - boneOrigin[2]) * scale + 8;

        float minZ = Math.min(fromZ, toZ);
        float maxZ = Math.max(fromZ, toZ);

        fromX = Math.max(MC_MIN, Math.min(MC_MAX, fromX));
        fromY = Math.max(MC_MIN, Math.min(MC_MAX, fromY));
        toX = Math.max(MC_MIN, Math.min(MC_MAX, toX));
        toY = Math.max(MC_MIN, Math.min(MC_MAX, toY));
        minZ = Math.max(MC_MIN, Math.min(MC_MAX, minZ));
        maxZ = Math.max(MC_MIN, Math.min(MC_MAX, maxZ));

        obj.add("from", createJsonArray(fromX, fromY, minZ));
        obj.add("to", createJsonArray(toX, toY, maxZ));

        float[] elRot = el.getRotation();
        if (elRot[0] != 0 || elRot[1] != 0 || elRot[2] != 0) {
            JsonObject rotation = new JsonObject();
            float[] elOrigin = el.getOrigin();
            float rotOriginX = (elOrigin[0] - boneOrigin[0]) * scale + 8;
            float rotOriginY = (elOrigin[1] - boneOrigin[1]) * scale + 8;
            float rotOriginZ = -(elOrigin[2] - boneOrigin[2]) * scale + 8;
            rotation.add("origin", createJsonArray(rotOriginX, rotOriginY, rotOriginZ));

            float absX = Math.abs(elRot[0]);
            float absY = Math.abs(elRot[1]);
            float absZ = Math.abs(elRot[2]);

            if (absX >= absY && absX >= absZ) {
                rotation.addProperty("axis", "x");
                rotation.addProperty("angle", snapAngle(-elRot[0]));
            } else if (absY >= absZ) {
                rotation.addProperty("axis", "y");
                rotation.addProperty("angle", snapAngle(-elRot[1]));
            } else {
                rotation.addProperty("axis", "z");
                rotation.addProperty("angle", snapAngle(elRot[2]));
            }

            if (scale != 1.0f) {
                rotation.addProperty("rescale", true);
            }

            obj.add("rotation", rotation);
        }

        JsonObject faces = new JsonObject();
        Map<String, BBFace> elFaces = el.getFaces();
        for (Map.Entry<String, BBFace> entry : elFaces.entrySet()) {
            String faceKey = entry.getKey();
            if (faceKey.equals("north")) faceKey = "south";
            else if (faceKey.equals("south")) faceKey = "north";

            BBFace face = entry.getValue();
            JsonObject faceObj = new JsonObject();
            faceObj.add("uv", createJsonArray(
                face.getUv()[0], face.getUv()[1],
                face.getUv()[2], face.getUv()[3]
            ));
            faceObj.addProperty("texture", "#" + face.getTextureIndex());
            faceObj.addProperty("rotation", face.getRotation());
            faceObj.addProperty("tintindex", 0);
            faces.add(faceKey, faceObj);
        }
        obj.add("faces", faces);

        return obj;
    }

    private float snapAngle(float angle) {
        float[] valid = {-45, -22.5f, 0, 22.5f, 45};
        float closest = 0;
        float minDiff = Float.MAX_VALUE;
        for (float v : valid) {
            float diff = Math.abs(angle - v);
            if (diff < minDiff) {
                minDiff = diff;
                closest = v;
            }
        }
        return closest;
    }

    private JsonArray createJsonArray(float... values) {
        JsonArray arr = new JsonArray();
        for (float v : values) {
            arr.add(v);
        }
        return arr;
    }
}
