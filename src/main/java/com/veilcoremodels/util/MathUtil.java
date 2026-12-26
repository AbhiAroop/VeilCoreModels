package com.veilcoremodels.util;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public class MathUtil {

    public static Matrix4f createTransformMatrix(float[] position, float[] rotation, float[] scale) {
        Matrix4f matrix = new Matrix4f().identity();

        matrix.translate(position[0], position[1], position[2]);

        matrix.rotateY((float) Math.toRadians(rotation[1]));
        matrix.rotateX((float) Math.toRadians(rotation[0]));
        matrix.rotateZ((float) Math.toRadians(rotation[2]));

        matrix.scale(scale[0], scale[1], scale[2]);

        return matrix;
    }

    public static Matrix4f createBoneMatrix(float[] origin, float[] rotation, float[] parentOrigin) {
        Matrix4f matrix = new Matrix4f().identity();

        float relX = (origin[0] - parentOrigin[0]) / 16f;
        float relY = (origin[1] - parentOrigin[1]) / 16f;
        float relZ = (origin[2] - parentOrigin[2]) / 16f;

        matrix.translate(relX, relY, relZ);

        if (rotation[1] != 0) matrix.rotateY((float) Math.toRadians(-rotation[1]));
        if (rotation[0] != 0) matrix.rotateX((float) Math.toRadians(-rotation[0]));
        if (rotation[2] != 0) matrix.rotateZ((float) Math.toRadians(rotation[2]));

        return matrix;
    }

    public static Vector3f extractTranslation(Matrix4f matrix) {
        return new Vector3f(matrix.m30(), matrix.m31(), matrix.m32());
    }

    public static float[] lerpVec3(float[] a, float[] b, float t) {
        return new float[]{
            a[0] + (b[0] - a[0]) * t,
            a[1] + (b[1] - a[1]) * t,
            a[2] + (b[2] - a[2]) * t
        };
    }

    public static float[] catmullRom(float[] p0, float[] p1, float[] p2, float[] p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        float[] result = new float[3];
        for (int i = 0; i < 3; i++) {
            result[i] = 0.5f * (
                (2 * p1[i]) +
                (-p0[i] + p2[i]) * t +
                (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t2 +
                (-p0[i] + 3 * p1[i] - 3 * p2[i] + p3[i]) * t3
            );
        }
        return result;
    }
}
