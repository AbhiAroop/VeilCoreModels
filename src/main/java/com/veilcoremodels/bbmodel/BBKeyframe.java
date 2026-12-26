package com.veilcoremodels.bbmodel;

public class BBKeyframe implements Comparable<BBKeyframe> {

    private float time;
    private float[] values = {0, 0, 0};
    private String interpolation = "linear";

    public float getTime() { return time; }
    public void setTime(float time) { this.time = time; }

    public float[] getValues() { return values; }
    public void setValues(float[] values) { this.values = values; }

    public String getInterpolation() { return interpolation; }
    public void setInterpolation(String interpolation) { this.interpolation = interpolation; }

    @Override
    public int compareTo(BBKeyframe other) {
        return Float.compare(this.time, other.time);
    }
}
