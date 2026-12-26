package com.veilcoremodels.bbmodel;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BBModel {

    private String name;
    private String modelFormat;
    private int formatVersion;
    private int resolutionWidth = 64;
    private int resolutionHeight = 64;
    private boolean boxUv;
    private Path sourcePath;

    private final List<BBTexture> textures = new ArrayList<>();
    private final Map<String, BBElement> elements = new HashMap<>();
    private final List<BBBone> bones = new ArrayList<>();
    private final List<BBAnimation> animations = new ArrayList<>();

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getModelFormat() { return modelFormat; }
    public void setModelFormat(String modelFormat) { this.modelFormat = modelFormat; }

    public int getFormatVersion() { return formatVersion; }
    public void setFormatVersion(int formatVersion) { this.formatVersion = formatVersion; }

    public int getResolutionWidth() { return resolutionWidth; }
    public void setResolutionWidth(int resolutionWidth) { this.resolutionWidth = resolutionWidth; }

    public int getResolutionHeight() { return resolutionHeight; }
    public void setResolutionHeight(int resolutionHeight) { this.resolutionHeight = resolutionHeight; }

    public boolean isBoxUv() { return boxUv; }
    public void setBoxUv(boolean boxUv) { this.boxUv = boxUv; }

    public List<BBTexture> getTextures() { return textures; }
    public Map<String, BBElement> getElements() { return elements; }
    public List<BBBone> getBones() { return bones; }
    public List<BBAnimation> getAnimations() { return animations; }

    public Path getSourcePath() { return sourcePath; }
    public void setSourcePath(Path sourcePath) { this.sourcePath = sourcePath; }
}
