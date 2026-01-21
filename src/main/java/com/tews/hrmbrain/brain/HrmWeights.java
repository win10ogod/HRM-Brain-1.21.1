package com.tews.hrmbrain.brain;

import java.util.Random;

public final class HrmWeights {
    public static final int L_DIM = 12;
    public static final int X_DIM = 20;
    public static final int H_DIM = SpeciesBrain.H_DIM;

    public final float[][] lFromX = new float[L_DIM][X_DIM];
    public final float[][] lFromH = new float[L_DIM][H_DIM];
    public final float[][] hFromL = new float[H_DIM][L_DIM];
    public final float[][] lGateFromX = new float[L_DIM][X_DIM];
    public final float[][] lGateFromH = new float[L_DIM][H_DIM];
    public final float[] lGateBias = new float[L_DIM];
    public final float[][] hGateFromL = new float[H_DIM][L_DIM];
    public final float[] hGateBias = new float[H_DIM];
    public final float[] lBias = new float[L_DIM];
    public final float[] hBias = new float[H_DIM];

    private HrmWeights() {}

    public static HrmWeights create(long seed) {
        HrmWeights w = new HrmWeights();
        Random random = new Random(seed ^ 0xC0FEBABE1234L);
        fill(w.lFromX, random, 0.35f);
        fill(w.lFromH, random, 0.25f);
        fill(w.hFromL, random, 0.30f);
        fill(w.lGateFromX, random, 0.20f);
        fill(w.lGateFromH, random, 0.18f);
        fill(w.hGateFromL, random, 0.18f);
        fill(w.lBias, random, 0.15f);
        fill(w.hBias, random, 0.15f);
        fill(w.lGateBias, random, 0.12f);
        fill(w.hGateBias, random, 0.12f);
        return w;
    }

    private static void fill(float[][] matrix, Random random, float scale) {
        for (int i = 0; i < matrix.length; i++) {
            for (int j = 0; j < matrix[i].length; j++) {
                matrix[i][j] = (random.nextFloat() - 0.5f) * scale;
            }
        }
    }

    private static void fill(float[] vector, Random random, float scale) {
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (random.nextFloat() - 0.5f) * scale;
        }
    }
}
