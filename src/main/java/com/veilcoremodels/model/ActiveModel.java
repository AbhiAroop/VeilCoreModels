package com.veilcoremodels.model;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.bbmodel.BBElement;
import com.veilcoremodels.blueprint.Blueprint;
import com.veilcoremodels.blueprint.BlueprintBone;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import org.bukkit.NamespacedKey;

import org.bukkit.block.Block;

import java.util.*;

public class ActiveModel {

    private static final double GRAVITY = -0.08;
    private static final double DRAG = 0.98;
    private static final float NAMETAG_GAP = 0.30f;

    private final String id;
    private final Blueprint blueprint;
    private Location location;
    private final List<ModelBoneInstance> rootBones = new ArrayList<>();
    private final Map<String, ModelBoneInstance> bonesByName = new HashMap<>();
    private float yaw;
    private Interaction hitboxEntity;
    private TextDisplay nametagEntity;
    private ModelBoneInstance nametagBone;
    private ModelBoneInstance headBone;
    private String nametagText;
    private double velocityY = 0;
    private boolean onGround = false;
    private boolean attached = false;

    public ActiveModel(String id, Blueprint blueprint, Location location) {
        this.id = id;
        this.blueprint = blueprint;
        this.location = location.clone();
        this.yaw = location.getYaw();
    }

    public void spawn() {
        VeilCoreModelsPlugin plugin = VeilCoreModelsPlugin.getInstance();
        Material baseItem = plugin.getVeilConfig().getBaseItem();

        for (BlueprintBone bpBone : blueprint.getRootBones()) {
            ModelBoneInstance boneInstance = createBoneInstance(bpBone, null, baseItem);
            rootBones.add(boneInstance);
        }

        spawnHitbox();
        updateTransforms(true);
        spawnNametag();
    }

    private void spawnHitbox() {
        BlueprintBone hitboxBone = findBone("hitbox");
        if (hitboxBone == null || !hitboxBone.hasElements()) return;

        float width = 1.0f;
        float height = 2.0f;
        for (BBElement el : hitboxBone.getElements()) {
            float dx = Math.abs(el.getTo()[0] - el.getFrom()[0]) / 16f;
            float dy = Math.abs(el.getTo()[1] - el.getFrom()[1]) / 16f;
            float dz = Math.abs(el.getTo()[2] - el.getFrom()[2]) / 16f;
            width = Math.max(dx, dz);
            height = dy;
        }

        final float w = width;
        final float h = height;
        hitboxEntity = location.getWorld().spawn(location, Interaction.class, entity -> {
            entity.setInteractionWidth(w);
            entity.setInteractionHeight(h);
            entity.setResponsive(true);
            entity.setPersistent(false);
        });
    }

    private void spawnNametag() {
        var config = VeilCoreModelsPlugin.getInstance().getVeilConfig();
        nametagEntity = location.getWorld().spawn(nametagLocation(), TextDisplay.class, entity -> {
            entity.text(Component.empty());
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            entity.setSeeThrough(false);
            entity.setPersistent(false);
            entity.setShadowed(true);
            entity.setLineWidth(400);
            entity.setViewRange(config.getViewRange() / 64f);
            entity.setTeleportDuration(Math.clamp(config.getInterpolationTicks(), 0, 59));
        });
    }

    Location nametagLocation() {
        // Billboard-local translations rotate with the viewer. Move the display
        // in world space using the same pose as this frame's item displays.
        Vector3f offset;
        if (nametagBone != null) {
            offset = nametagBone.pivotPosition();
        } else {
            offset = headBone != null ? headBone.pivotPosition() : new Vector3f();
            float top = Float.NEGATIVE_INFINITY;
            for (ModelBoneInstance bone : bonesByName.values()) {
                if (bone.getEntity() != null) top = Math.max(top, bone.topY());
            }
            offset.y = Float.isFinite(top) ? top + NAMETAG_GAP : 2.5f;
        }
        return displayOrigin().add(offset.x, offset.y, offset.z);
    }

    private BlueprintBone findBone(String name) {
        return blueprint.findBone(name);
    }

    private ModelBoneInstance createBoneInstance(BlueprintBone bpBone, ModelBoneInstance parent, Material baseItem) {
        ModelBoneInstance instance = new ModelBoneInstance(bpBone);
        instance.setParent(parent);
        bonesByName.put(bpBone.getName(), instance);
        String boneName = bpBone.getName();
        if (boneName.equalsIgnoreCase("nametag") || boneName.equalsIgnoreCase("name_tag") || boneName.equalsIgnoreCase("tag_name")) {
            nametagBone = instance;
        } else if (boneName.equalsIgnoreCase("head") || boneName.equalsIgnoreCase("hi_head")) {
            headBone = instance;
        }

        if (bpBone.hasElements() && !bpBone.getName().equalsIgnoreCase("hitbox")) {
            ItemDisplay display = location.getWorld().spawn(displayOrigin(), ItemDisplay.class, entity -> {
                entity.setPersistent(false);
                ItemStack item = new ItemStack(baseItem);
                ItemMeta meta = item.getItemMeta();
                if (bpBone.getItemModelKey() != null) {
                    meta.setItemModel(new NamespacedKey("veilcore", bpBone.getItemModelKey()));
                } else {
                    meta.setCustomModelData(bpBone.getCustomModelData());
                }
                if (meta instanceof org.bukkit.inventory.meta.LeatherArmorMeta) {
                    ((org.bukkit.inventory.meta.LeatherArmorMeta) meta).setColor(Color.WHITE);
                }
                item.setItemMeta(meta);
                entity.setItemStack(item);
                entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);

                VeilCoreModelsPlugin p = VeilCoreModelsPlugin.getInstance();
                entity.setViewRange((float) p.getVeilConfig().getViewRange() / 64f);
                entity.setInterpolationDuration(p.getVeilConfig().getInterpolationTicks());
            });
            instance.setEntity(display);
        }

        for (BlueprintBone childBp : bpBone.getChildren()) {
            ModelBoneInstance childInstance = createBoneInstance(childBp, instance, baseItem);
            instance.getChildren().add(childInstance);
        }

        return instance;
    }

    public void updateTransforms() {
        updateTransforms(false);
    }

    // FIXED displays apply their own yaw and pitch before the bone matrix.
    // Keep them upright and apply the model's heading exactly once, at the root.
    Location displayOrigin() {
        return location.clone().setRotation(0, 0);
    }

    Matrix4f rootTransform() {
        // ModelJsonWriter reflects Blockbench -Z to Minecraft +Z (yaw zero).
        return new Matrix4f().rotationY((float) Math.toRadians(-yaw));
    }

    public void updateTransforms(boolean teleport) {
        Matrix4f baseMatrix = rootTransform();
        Location origin = displayOrigin();

        int interpTicks = VeilCoreModelsPlugin.getInstance().getVeilConfig().getInterpolationTicks();

        for (ModelBoneInstance root : rootBones) {
            root.updateTransform(baseMatrix, origin, interpTicks, teleport);
        }

        if (hitboxEntity != null && !hitboxEntity.isDead()) {
            hitboxEntity.teleport(location);
        }
        if (nametagEntity != null && !nametagEntity.isDead()) {
            nametagEntity.teleport(nametagLocation());
        }
    }

    public void destroy() {
        for (ModelBoneInstance root : rootBones) {
            root.destroy();
        }
        rootBones.clear();
        bonesByName.clear();
        headBone = null;
        nametagBone = null;
        if (hitboxEntity != null && !hitboxEntity.isDead()) {
            hitboxEntity.remove();
        }
        if (nametagEntity != null && !nametagEntity.isDead()) {
            nametagEntity.remove();
        }
    }

    public void tickGravity() {
        if (onGround && velocityY <= 0) {
            Block below = location.clone().subtract(0, 0.05, 0).getBlock();
            if (below.getType().isSolid()) {
                velocityY = 0;
                return;
            }
            onGround = false;
        }

        velocityY += GRAVITY;
        velocityY *= DRAG;

        double newY = location.getY() + velocityY;

        Location check = location.clone();
        check.setY(newY);
        Block blockAt = check.getBlock();

        if (blockAt.getType().isSolid() && velocityY < 0) {
            newY = blockAt.getY() + 1;
            velocityY = 0;
            onGround = true;
        }

        location.setY(newY);
    }

    public void teleport(Location location) {
        this.location = location;
        this.velocityY = 0;
        this.onGround = false;
        updateTransforms(true);
    }

    public String getId() { return id; }
    public Blueprint getBlueprint() { return blueprint; }
    public Location getLocation() { return location; }
    public List<ModelBoneInstance> getRootBones() { return rootBones; }
    public Map<String, ModelBoneInstance> getBonesByName() { return bonesByName; }

    public float getYaw() { return yaw; }
    public void setYaw(float yaw) { this.yaw = yaw; }

    public boolean isAttached() { return attached; }
    public void setAttached(boolean attached) { this.attached = attached; }

    public Interaction getHitboxEntity() { return hitboxEntity; }
    public TextDisplay getNametagEntity() { return nametagEntity; }

    public void setGlowing(boolean glowing) {
        for (ModelBoneInstance bone : bonesByName.values()) {
            ItemDisplay display = bone.getEntity();
            if (display != null && !display.isDead()) {
                display.setGlowing(glowing);
            }
        }
    }

    public List<ItemDisplay> getDisplayEntities() {
        List<ItemDisplay> displays = new ArrayList<>();
        for (ModelBoneInstance bone : bonesByName.values()) {
            ItemDisplay display = bone.getEntity();
            if (display != null && !display.isDead()) {
                displays.add(display);
            }
        }
        return displays;
    }

    public void setNametag(String text) {
        if (Objects.equals(nametagText, text)) return;
        this.nametagText = text;
        if (nametagEntity != null && !nametagEntity.isDead()) {
            if (text == null || text.isEmpty()) {
                nametagEntity.text(Component.empty());
            } else {
                var serializer = text.indexOf('§') >= 0
                    ? LegacyComponentSerializer.legacySection() : LegacyComponentSerializer.legacyAmpersand();
                nametagEntity.text(serializer.deserialize(text));
            }
        }
    }
}
