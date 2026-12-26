package com.veilcoremodels.bbmodel;

import java.util.ArrayList;
import java.util.List;

public class BBAnimator {

    private String boneName;
    private String boneUuid;
    private final List<BBKeyframe> rotationKeyframes = new ArrayList<>();
    private final List<BBKeyframe> positionKeyframes = new ArrayList<>();
    private final List<BBKeyframe> scaleKeyframes = new ArrayList<>();

    public String getBoneName() { return boneName; }
    public void setBoneName(String boneName) { this.boneName = boneName; }

    public String getBoneUuid() { return boneUuid; }
    public void setBoneUuid(String boneUuid) { this.boneUuid = boneUuid; }

    public List<BBKeyframe> getRotationKeyframes() { return rotationKeyframes; }
    public List<BBKeyframe> getPositionKeyframes() { return positionKeyframes; }
    public List<BBKeyframe> getScaleKeyframes() { return scaleKeyframes; }

    public List<BBKeyframe> getKeyframes(String channel) {
        return switch (channel) {
            case "rotation" -> rotationKeyframes;
            case "position" -> positionKeyframes;
            case "scale" -> scaleKeyframes;
            default -> List.of();
        };
    }
}
