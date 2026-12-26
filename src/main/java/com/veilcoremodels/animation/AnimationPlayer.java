package com.veilcoremodels.animation;

import com.veilcoremodels.bbmodel.BBAnimation;
import com.veilcoremodels.bbmodel.BBAnimator;
import com.veilcoremodels.model.ActiveModel;
import com.veilcoremodels.model.ModelBoneInstance;

import java.util.*;

public class AnimationPlayer {

    private final ActiveModel model;
    private final Map<String, AnimationState> activeAnimations = new LinkedHashMap<>();

    private static final float TICK_DURATION = 1f / 20f; // 50ms per tick

    public AnimationPlayer(ActiveModel model) {
        this.model = model;
    }

    public void playAnimation(String name, float speed) {
        BBAnimation anim = model.getBlueprint().getAnimations().get(name);
        if (anim == null) return;

        AnimationState state = new AnimationState(anim);
        state.setSpeed(speed);
        activeAnimations.put(name, state);
    }

    public void stopAnimation(String name) {
        activeAnimations.remove(name);
        // Reset bone transforms if no active animations
        if (activeAnimations.isEmpty()) {
            resetAllBones();
        }
    }

    public void stopAll() {
        activeAnimations.clear();
        resetAllBones();
    }

    public void tick() {
        // Advance all animation states
        for (AnimationState state : activeAnimations.values()) {
            state.tick(TICK_DURATION);
        }

        // Remove finished once-animations
        activeAnimations.values().removeIf(AnimationState::isFinished);

        if (activeAnimations.isEmpty()) {
            resetAllBones();
            model.updateTransforms();
            return;
        }

        // Reset all bones
        for (ModelBoneInstance bone : model.getBonesByName().values()) {
            bone.resetAnimation();
        }

        // Apply animations (last added = highest priority)
        for (AnimationState state : activeAnimations.values()) {
            applyAnimation(state);
        }

        // Update display entity transforms
        model.updateTransforms();
    }

    private void applyAnimation(AnimationState state) {
        BBAnimation anim = state.getAnimation();
        float time = state.getCurrentTime();
        float weight = state.getWeight();

        for (Map.Entry<String, BBAnimator> entry : anim.getAnimators().entrySet()) {
            BBAnimator animator = entry.getValue();

            // Try to find bone by UUID first, then by name
            ModelBoneInstance bone = model.getBonesByName().get(animator.getBoneName());
            if (bone == null) {
                // Try looking up by UUID in blueprint
                var bpBone = model.getBlueprint().getBonesByUuid().get(entry.getKey());
                if (bpBone != null) {
                    bone = model.getBonesByName().get(bpBone.getName());
                }
            }
            if (bone == null) continue;

            // Rotation
            if (!animator.getRotationKeyframes().isEmpty()) {
                float[] rot = Interpolator.interpolate(animator.getRotationKeyframes(), time);
                if (rot != null) {
                    float[] current = bone.getAnimRotation();
                    bone.setAnimRotation(new float[]{
                        current[0] + rot[0] * weight,
                        current[1] + rot[1] * weight,
                        current[2] + rot[2] * weight
                    });
                }
            }

            // Position
            if (!animator.getPositionKeyframes().isEmpty()) {
                float[] pos = Interpolator.interpolate(animator.getPositionKeyframes(), time);
                if (pos != null) {
                    float[] current = bone.getAnimPosition();
                    bone.setAnimPosition(new float[]{
                        current[0] + pos[0] * weight,
                        current[1] + pos[1] * weight,
                        current[2] + pos[2] * weight
                    });
                }
            }

            // Scale
            if (!animator.getScaleKeyframes().isEmpty()) {
                float[] scl = Interpolator.interpolate(animator.getScaleKeyframes(), time);
                if (scl != null) {
                    float[] current = bone.getAnimScale();
                    bone.setAnimScale(new float[]{
                        current[0] * (scl[0] != 0 ? scl[0] : 1) * weight + (1 - weight),
                        current[1] * (scl[1] != 0 ? scl[1] : 1) * weight + (1 - weight),
                        current[2] * (scl[2] != 0 ? scl[2] : 1) * weight + (1 - weight)
                    });
                }
            }
        }
    }

    private void resetAllBones() {
        for (ModelBoneInstance bone : model.getBonesByName().values()) {
            bone.resetAnimation();
        }
        model.updateTransforms();
    }

    public boolean hasAnimation(String name) {
        return activeAnimations.containsKey(name);
    }

    public boolean hasActiveAnimations() {
        return !activeAnimations.isEmpty();
    }

    public Set<String> getActiveAnimationNames() {
        return activeAnimations.keySet();
    }
}
