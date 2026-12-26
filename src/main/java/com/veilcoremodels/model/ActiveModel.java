package com.veilcoremodels.model;

import com.veilcoremodels.VeilCoreModelsPlugin;
import com.veilcoremodels.bbmodel.BBElement;
import com.veilcoremodels.blueprint.Blueprint;
import com.veilcoremodels.blueprint.BlueprintBone;
import net.kyori.adventure.text.Component;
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

import org.bukkit.NamespacedKey;

import org.bukkit.block.Block;

import java.util.*;

public class ActiveModel {

    private static final double GRAVITY = -0.08;
    private static final double DRAG = 0.98;

    private final String id;
    private final Blueprint blueprint;
    private Location location;
    private final List<ModelBoneInstance> rootBones = new ArrayList<>();
    private final Map<String, ModelBoneInstance> bonesByName = new HashMap<>();
    private float yaw = 0;
    private Interaction hitboxEntity;
    private TextDisplay nametagEntity;
    private String nametagText;
    private double velocityY = 0;
    private boolean onGround = false;

    public ActiveModel(String id, Blueprint blueprint, Location location) {
        this.id = id;
        this.blueprint = blueprint;
        this.location = location;
    }

    public void spawn() {
        VeilCoreModelsPlugin plugin = VeilCoreModelsPlugin.getInstance();
        Material baseItem = plugin.getVeilConfig().getBaseItem();

        for (BlueprintBone bpBone : blueprint.getRootBones()) {
            ModelBoneInstance boneInstance = createBoneInstance(bpBone, null, baseItem);
            rootBones.add(boneInstance);
        }

        spawnHitbox();
        spawnNametag();
        updateTransforms(true);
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
        });
    }

    private void spawnNametag() {
        BlueprintBone nametagBone = findBone("nametag");
        if (nametagBone == null) {
            nametagBone = findBone("name_tag");
        }

        nametagEntity = location.getWorld().spawn(location.clone().add(0, 2.5, 0), TextDisplay.class, entity -> {
            entity.text(Component.empty());
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            entity.setSeeThrough(false);
            entity.setViewRange(1.0f);
        });
    }

    private BlueprintBone findBone(String name) {
        return blueprint.findBone(name);
    }

    private ModelBoneInstance createBoneInstance(BlueprintBone bpBone, ModelBoneInstance parent, Material baseItem) {
        ModelBoneInstance instance = new ModelBoneInstance(bpBone);
        instance.setParent(parent);
        bonesByName.put(bpBone.getName(), instance);

        if (bpBone.hasElements() && !bpBone.getName().equalsIgnoreCase("hitbox")) {
            ItemDisplay display = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
                ItemStack item = new ItemStack(baseItem);
                ItemMeta meta = item.getItemMeta();
                if (bpBone.getItemModelKey() != null) {
                    meta.setItemModel(new NamespacedKey("veilcore", bpBone.getItemModelKey()));
                } else {
                    meta.setCustomModelData(bpBone.getCustomModelData());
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

    public void updateTransforms(boolean teleport) {
        Matrix4f baseMatrix = new Matrix4f().identity();
        baseMatrix.rotateY((float) Math.toRadians(-yaw));

        int interpTicks = VeilCoreModelsPlugin.getInstance().getVeilConfig().getInterpolationTicks();

        for (ModelBoneInstance root : rootBones) {
            root.updateTransform(baseMatrix, location, interpTicks, teleport);
        }

        if (hitboxEntity != null && !hitboxEntity.isDead()) {
            hitboxEntity.teleport(location);
        }
        if (nametagEntity != null && !nametagEntity.isDead()) {
            ModelBoneInstance nametagBone = bonesByName.get("nametag");
            if (nametagBone == null) nametagBone = bonesByName.get("name_tag");
            double yOffset = 2.5;
            if (nametagBone != null) {
                yOffset = nametagBone.getBlueprint().getOrigin()[1] / 16.0;
            }
            nametagEntity.teleport(location.clone().add(0, yOffset, 0));
        }
    }

    public void destroy() {
        for (ModelBoneInstance root : rootBones) {
            root.destroy();
        }
        rootBones.clear();
        bonesByName.clear();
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

        if (newY != location.getY()) {
            location.setY(newY);
            updateTransforms(true);
        }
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

    public Interaction getHitboxEntity() { return hitboxEntity; }
    public TextDisplay getNametagEntity() { return nametagEntity; }

    public void setNametag(String text) {
        this.nametagText = text;
        if (nametagEntity != null && !nametagEntity.isDead()) {
            if (text == null || text.isEmpty()) {
                nametagEntity.text(Component.empty());
            } else {
                nametagEntity.text(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                    .legacyAmpersand().deserialize(text));
            }
        }
    }
}
