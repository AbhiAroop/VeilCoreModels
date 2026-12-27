package com.veilcoremodels.bbmodel;

import com.google.gson.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Logger;

public class BBModelParser {

    private final Logger logger;

    public BBModelParser(Logger logger) {
        this.logger = logger;
    }

    public BBModel parse(Path file) throws IOException {
        String json = Files.readString(file);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        BBModel model = new BBModel();
        model.setSourcePath(file);
        String fileName = file.getFileName().toString().replace(".bbmodel", "");
        model.setName(root.has("name") ? root.get("name").getAsString() : fileName);

        if (root.has("meta") && root.getAsJsonObject("meta").has("model_format")) {
            model.setModelFormat(root.getAsJsonObject("meta").get("model_format").getAsString());
        } else if (root.has("model_format")) {
            model.setModelFormat(root.get("model_format").getAsString());
        } else {
            model.setModelFormat("bedrock");
        }

        JsonObject meta = root.has("meta") ? root.getAsJsonObject("meta") : root;
        JsonElement fv = meta.has("format_version") ? meta.get("format_version") : root.get("format_version");
        if (fv != null) {
            if (fv.isJsonPrimitive()) {
                if (fv.getAsJsonPrimitive().isNumber()) {
                    model.setFormatVersion(fv.getAsInt());
                } else {
                    try { model.setFormatVersion(Integer.parseInt(fv.getAsString().split("\\.")[0])); }
                    catch (Exception ignored) {}
                }
            }
        }

        parseResolution(root, model);
        parseBoxUv(root, model);
        parseTextures(root, model);
        parseElements(root, model);
        parseBoneHierarchy(root, model);
        parseAnimations(root, model);

        return model;
    }

    private void parseResolution(JsonObject root, BBModel model) {
        if (root.has("resolution")) {
            JsonElement resEl = root.get("resolution");
            if (resEl.isJsonObject()) {
                JsonObject res = resEl.getAsJsonObject();
                model.setResolutionWidth(res.has("width") ? res.get("width").getAsInt() : 64);
                model.setResolutionHeight(res.has("height") ? res.get("height").getAsInt() : 64);
            } else if (resEl.isJsonArray()) {
                JsonArray resArr = resEl.getAsJsonArray();
                if (resArr.size() >= 2) {
                    model.setResolutionWidth(resArr.get(0).getAsInt());
                    model.setResolutionHeight(resArr.get(1).getAsInt());
                }
            }
        }
    }

    private void parseBoxUv(JsonObject root, BBModel model) {
        if (root.has("meta") && root.getAsJsonObject("meta").has("box_uv")) {
            model.setBoxUv(root.getAsJsonObject("meta").get("box_uv").getAsBoolean());
        } else if (root.has("box_uv")) {
            model.setBoxUv(root.get("box_uv").getAsBoolean());
        }
    }

    private void parseTextures(JsonObject root, BBModel model) {
        if (!root.has("textures")) return;

        JsonElement texEl = root.get("textures");
        if (texEl.isJsonArray()) {
            JsonArray texArr = texEl.getAsJsonArray();
            for (int i = 0; i < texArr.size(); i++) {
                model.getTextures().add(parseTexture(texArr.get(i).getAsJsonObject(), i));
            }
        } else if (texEl.isJsonObject()) {
            JsonObject texObj = texEl.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : texObj.entrySet()) {
                if (entry.getValue().isJsonObject()) {
                    int idx;
                    try { idx = Integer.parseInt(entry.getKey()); }
                    catch (NumberFormatException e) { idx = model.getTextures().size(); }
                    model.getTextures().add(parseTexture(entry.getValue().getAsJsonObject(), idx));
                }
            }
        }
    }

    private BBTexture parseTexture(JsonObject obj, int index) {
        BBTexture tex = new BBTexture();
        tex.setId(obj.has("id") ? obj.get("id").getAsString() : String.valueOf(index));
        tex.setName(obj.has("name") ? obj.get("name").getAsString() : "texture_" + index);
        tex.setUuid(obj.has("uuid") ? obj.get("uuid").getAsString() : UUID.randomUUID().toString());

        if (obj.has("source")) {
            tex.setSource(obj.get("source").getAsString());
        }

        tex.setWidth(obj.has("width") ? obj.get("width").getAsInt() : 0);
        tex.setHeight(obj.has("height") ? obj.get("height").getAsInt() : 0);

        return tex;
    }

    private void parseElements(JsonObject root, BBModel model) {
        if (!root.has("elements")) return;
        JsonArray elements = root.getAsJsonArray("elements");

        for (JsonElement el : elements) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();

            // Locators (e.g. the mouth) have a position but no cube bounds. Inventing
            // a default cube for one changes the size and alignment of the whole bone.
            if (obj.has("type") && "locator".equals(obj.get("type").getAsString())) continue;
            BBElement element = new BBElement();
            element.setUuid(obj.has("uuid") ? obj.get("uuid").getAsString() : UUID.randomUUID().toString());
            element.setName(obj.has("name") ? obj.get("name").getAsString() : "cube");

            element.setFrom(readFloatArray(obj, "from", new float[]{0, 0, 0}));
            element.setTo(readFloatArray(obj, "to", new float[]{16, 16, 16}));
            element.setRotation(readFloatArray(obj, "rotation", new float[]{0, 0, 0}));
            element.setOrigin(readFloatArray(obj, "origin", new float[]{0, 0, 0}));

            if (obj.has("inflate")) {
                element.setInflate(obj.get("inflate").getAsFloat());
            }

            if (model.isBoxUv() && obj.has("uv_offset")) {
                expandBoxUv(obj, element, model);
            } else if (obj.has("faces")) {
                parseFaces(obj.getAsJsonObject("faces"), element, model);
            }

            model.getElements().put(element.getUuid(), element);
        }
    }

    private void expandBoxUv(JsonObject obj, BBElement element, BBModel model) {
        float[] uvOffset = readFloatArray(obj, "uv_offset", new float[]{0, 0});

        float dx = Math.abs(element.getTo()[0] - element.getFrom()[0]);
        float dy = Math.abs(element.getTo()[1] - element.getFrom()[1]);
        float dz = Math.abs(element.getTo()[2] - element.getFrom()[2]);

        float u = uvOffset[0];
        float v = uvOffset[1];

        float texW = model.getResolutionWidth();
        float texH = model.getResolutionHeight();

        // North face (front)
        BBFace north = new BBFace();
        north.setUv(normalizeUv(u + dz, v + dz, u + dz + dx, v + dz + dy, texW, texH));
        north.setTextureIndex(0);
        element.getFaces().put("north", north);

        // South face (back)
        BBFace south = new BBFace();
        south.setUv(normalizeUv(u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy, texW, texH));
        south.setTextureIndex(0);
        element.getFaces().put("south", south);

        // East face (right)
        BBFace east = new BBFace();
        east.setUv(normalizeUv(u, v + dz, u + dz, v + dz + dy, texW, texH));
        east.setTextureIndex(0);
        element.getFaces().put("east", east);

        // West face (left)
        BBFace west = new BBFace();
        west.setUv(normalizeUv(u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy, texW, texH));
        west.setTextureIndex(0);
        element.getFaces().put("west", west);

        // Up face (top) - flipped winding to match Minecraft convention
        BBFace up = new BBFace();
        up.setUv(normalizeUv(u + dz + dx, v + dz, u + dz, v, texW, texH));
        up.setTextureIndex(0);
        element.getFaces().put("up", up);

        // Down face (bottom) - only U flipped to match Minecraft convention
        BBFace down = new BBFace();
        down.setUv(normalizeUv(u + dz + dx + dx, v, u + dz + dx, v + dz, texW, texH));
        down.setTextureIndex(0);
        element.getFaces().put("down", down);
    }

    private float[] normalizeUv(float u1, float v1, float u2, float v2, float texW, float texH) {
        return new float[]{
            (u1 / texW) * 16f,
            (v1 / texH) * 16f,
            (u2 / texW) * 16f,
            (v2 / texH) * 16f
        };
    }

    private void parseFaces(JsonObject facesObj, BBElement element, BBModel model) {
        String[] faceNames = {"north", "south", "east", "west", "up", "down"};
        float texW = model.getResolutionWidth();
        float texH = model.getResolutionHeight();

        for (String faceName : faceNames) {
            if (!facesObj.has(faceName)) continue;
            JsonObject faceObj = facesObj.getAsJsonObject(faceName);

            // A null or -1 texture is Blockbench's marker for an untextured face.
            int textureIndex = readFaceTexture(faceObj.get("texture"));
            if (textureIndex < 0 || textureIndex >= model.getTextures().size()) continue;

            BBFace face = new BBFace();
            face.setTextureIndex(textureIndex);

            if (faceObj.has("uv")) {
                JsonElement uvEl = faceObj.get("uv");
                if (uvEl.isJsonArray()) {
                    JsonArray uvArr = uvEl.getAsJsonArray();
                    face.setUv(normalizeUv(
                        uvArr.get(0).getAsFloat(),
                        uvArr.get(1).getAsFloat(),
                        uvArr.get(2).getAsFloat(),
                        uvArr.get(3).getAsFloat(),
                        texW, texH
                    ));
                }
            }

            if (faceObj.has("rotation")) {
                face.setRotation(faceObj.get("rotation").getAsInt());
            }

            element.getFaces().put(faceName, face);
        }
    }

    private int readFaceTexture(JsonElement reference) {
        if (reference == null || !reference.isJsonPrimitive()) return -1;
        String index = reference.getAsString();
        if (index.startsWith("#")) index = index.substring(1);
        try {
            return Integer.parseInt(index);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void parseBoneHierarchy(JsonObject root, BBModel model) {
        if (!root.has("outliner")) return;
        JsonArray outliner = root.getAsJsonArray("outliner");

        for (JsonElement el : outliner) {
            if (el.isJsonObject()) {
                BBBone bone = parseBone(el.getAsJsonObject(), null);
                model.getBones().add(bone);
            } else if (el.isJsonPrimitive()) {
                // Top-level element UUID without a bone - create a default bone
                String uuid = el.getAsString();
                if (model.getElements().containsKey(uuid)) {
                    BBBone defaultBone = findOrCreateDefaultBone(model);
                    defaultBone.getElementUuids().add(uuid);
                }
            }
        }
    }

    private BBBone findOrCreateDefaultBone(BBModel model) {
        for (BBBone bone : model.getBones()) {
            if ("root".equals(bone.getName())) return bone;
        }
        BBBone root = new BBBone();
        root.setName("root");
        root.setUuid(UUID.randomUUID().toString());
        model.getBones().add(root);
        return root;
    }

    private BBBone parseBone(JsonObject obj, BBBone parent) {
        BBBone bone = new BBBone();
        bone.setName(obj.has("name") ? obj.get("name").getAsString() : "bone");
        bone.setUuid(obj.has("uuid") ? obj.get("uuid").getAsString() : UUID.randomUUID().toString());
        bone.setOrigin(readFloatArray(obj, "origin", new float[]{0, 0, 0}));
        bone.setRotation(readFloatArray(obj, "rotation", new float[]{0, 0, 0}));
        bone.setParent(parent);

        if (obj.has("visibility")) {
            bone.setVisible(obj.get("visibility").getAsBoolean());
        }

        if (obj.has("children")) {
            JsonArray children = obj.getAsJsonArray("children");
            for (JsonElement child : children) {
                if (child.isJsonObject()) {
                    BBBone childBone = parseBone(child.getAsJsonObject(), bone);
                    bone.getChildren().add(childBone);
                } else if (child.isJsonPrimitive()) {
                    bone.getElementUuids().add(child.getAsString());
                }
            }
        }

        return bone;
    }

    private void parseAnimations(JsonObject root, BBModel model) {
        if (!root.has("animations")) return;
        JsonArray anims = root.getAsJsonArray("animations");

        for (JsonElement el : anims) {
            if (!el.isJsonObject()) continue;
            JsonObject animObj = el.getAsJsonObject();

            BBAnimation anim = new BBAnimation();
            anim.setUuid(animObj.has("uuid") ? animObj.get("uuid").getAsString() : UUID.randomUUID().toString());
            anim.setName(animObj.has("name") ? animObj.get("name").getAsString() : "animation");
            anim.setLength(animObj.has("length") ? animObj.get("length").getAsFloat() : 1.0f);

            if (animObj.has("loop")) {
                JsonElement loopEl = animObj.get("loop");
                if (loopEl.isJsonPrimitive()) {
                    if (loopEl.getAsJsonPrimitive().isBoolean()) {
                        anim.setLoopMode(loopEl.getAsBoolean() ? BBAnimation.LoopMode.LOOP : BBAnimation.LoopMode.ONCE);
                    } else {
                        anim.setLoopMode(BBAnimation.LoopMode.fromString(loopEl.getAsString()));
                    }
                }
            }

            if (animObj.has("animators")) {
                JsonObject animators = animObj.getAsJsonObject("animators");
                for (Map.Entry<String, JsonElement> entry : animators.entrySet()) {
                    if (!entry.getValue().isJsonObject()) continue;
                    BBAnimator animator = parseAnimator(entry.getKey(), entry.getValue().getAsJsonObject(),
                            model.getFormatVersion() > 0 && model.getFormatVersion() < 5);
                    anim.getAnimators().put(entry.getKey(), animator);
                }
            }

            model.getAnimations().add(anim);
        }
    }

    private BBAnimator parseAnimator(String boneUuid, JsonObject obj, boolean legacyAxes) {
        BBAnimator animator = new BBAnimator();
        animator.setBoneUuid(boneUuid);

        if (obj.has("name")) {
            animator.setBoneName(obj.get("name").getAsString());
        }

        if (obj.has("keyframes")) {
            JsonArray keyframes = obj.getAsJsonArray("keyframes");
            for (JsonElement kfEl : keyframes) {
                if (!kfEl.isJsonObject()) continue;
                JsonObject kfObj = kfEl.getAsJsonObject();

                String channel = kfObj.has("channel") ? kfObj.get("channel").getAsString() : "rotation";
                if ("particle".equals(channel) || "sound".equals(channel) || "timeline".equals(channel)) continue;

                BBKeyframe keyframe = new BBKeyframe();
                keyframe.setTime(kfObj.has("time") ? kfObj.get("time").getAsFloat() : 0);
                keyframe.setInterpolation(kfObj.has("interpolation") ? kfObj.get("interpolation").getAsString() : "linear");
                if (keyframe.getInterpolation() == null) keyframe.setInterpolation("linear");

                if (kfObj.has("data_points") && kfObj.getAsJsonArray("data_points").size() > 0) {
                    JsonObject dp = kfObj.getAsJsonArray("data_points").get(0).getAsJsonObject();
                    float x = parseAnimValue(dp, "x");
                    float y = parseAnimValue(dp, "y");
                    float z = parseAnimValue(dp, "z");
                    // Pre-5.0 .bbmodel keyframes use different axes from the rest pose.
                    // Normalize them before the renderer converts the full pose to Minecraft.
                    if (legacyAxes) {
                        if ("position".equals(channel) || "rotation".equals(channel)) x = -x;
                        if ("rotation".equals(channel)) y = -y;
                    }
                    keyframe.setValues(new float[]{x, y, z});
                }

                animator.getKeyframes(channel).add(keyframe);
            }
        }

        Collections.sort(animator.getRotationKeyframes());
        Collections.sort(animator.getPositionKeyframes());
        Collections.sort(animator.getScaleKeyframes());

        return animator;
    }

    private float parseAnimValue(JsonObject dp, String key) {
        if (!dp.has(key)) return 0;
        JsonElement el = dp.get(key);
        if (el.isJsonPrimitive()) {
            if (el.getAsJsonPrimitive().isNumber()) {
                return el.getAsFloat();
            }
            try {
                return Float.parseFloat(el.getAsString());
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    private float[] readFloatArray(JsonObject obj, String key, float[] defaultVal) {
        if (!obj.has(key)) return defaultVal;
        JsonElement el = obj.get(key);
        if (el.isJsonArray()) {
            JsonArray arr = el.getAsJsonArray();
            float[] result = new float[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                result[i] = arr.get(i).getAsFloat();
            }
            return result;
        }
        return defaultVal;
    }
}
