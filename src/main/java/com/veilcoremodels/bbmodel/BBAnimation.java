package com.veilcoremodels.bbmodel;

import java.util.HashMap;
import java.util.Map;

public class BBAnimation {

    private String uuid;
    private String name;
    private float length;
    private LoopMode loopMode = LoopMode.ONCE;
    private final Map<String, BBAnimator> animators = new HashMap<>();

    public enum LoopMode {
        ONCE, LOOP, HOLD;

        public static LoopMode fromString(String s) {
            if (s == null) return ONCE;
            return switch (s.toLowerCase()) {
                case "loop" -> LOOP;
                case "hold" -> HOLD;
                default -> ONCE;
            };
        }
    }

    public String getUuid() { return uuid; }
    public void setUuid(String uuid) { this.uuid = uuid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public float getLength() { return length; }
    public void setLength(float length) { this.length = length; }

    public LoopMode getLoopMode() { return loopMode; }
    public void setLoopMode(LoopMode loopMode) { this.loopMode = loopMode; }

    public Map<String, BBAnimator> getAnimators() { return animators; }
}
