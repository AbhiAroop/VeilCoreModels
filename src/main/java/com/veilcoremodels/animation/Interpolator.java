package com.veilcoremodels.animation;

import com.veilcoremodels.bbmodel.BBKeyframe;
import com.veilcoremodels.util.MathUtil;

import java.util.List;

public class Interpolator {

    public static float[] interpolate(List<BBKeyframe> keyframes, float time) {
        if (keyframes.isEmpty()) return null;
        if (keyframes.size() == 1) return keyframes.get(0).getValues().clone();

        // Find bracketing keyframes
        int idx = 0;
        for (int i = 0; i < keyframes.size(); i++) {
            if (keyframes.get(i).getTime() <= time) {
                idx = i;
            } else {
                break;
            }
        }

        BBKeyframe kf0 = keyframes.get(idx);

        if (idx >= keyframes.size() - 1) {
            return kf0.getValues().clone();
        }

        BBKeyframe kf1 = keyframes.get(idx + 1);

        float duration = kf1.getTime() - kf0.getTime();
        float t = duration > 0 ? (time - kf0.getTime()) / duration : 0;
        t = Math.max(0, Math.min(1, t));

        String interp = kf0.getInterpolation();
        if ("catmullrom".equals(interp)) {
            float[] p0 = idx > 0 ? keyframes.get(idx - 1).getValues() : kf0.getValues();
            float[] p1 = kf0.getValues();
            float[] p2 = kf1.getValues();
            float[] p3 = idx + 2 < keyframes.size() ? keyframes.get(idx + 2).getValues() : kf1.getValues();
            return MathUtil.catmullRom(p0, p1, p2, p3, t);
        }

        // Linear interpolation (default)
        return MathUtil.lerpVec3(kf0.getValues(), kf1.getValues(), t);
    }
}
