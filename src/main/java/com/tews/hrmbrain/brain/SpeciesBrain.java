package com.tews.hrmbrain.brain;

import java.util.Random;

import com.tews.hrmbrain.HrmBrainMod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

public final class SpeciesBrain {
    public static final int H_DIM = 12;

    public static final int IDX_AGGRESSION = 0;
    public static final int IDX_CAUTION = 1;
    public static final int IDX_STRAFE = 2;
    public static final int IDX_KITE = 3;
    public static final int IDX_ADVANCE = 4;
    public static final int IDX_COORDINATION = 5;
    public static final int IDX_FOCUS = 6;
    public static final int IDX_ADAPT = 7;
    public static final int IDX_RETREAT = 8;

    private final ResourceLocation speciesId;
    private final float[] h;
    private final float[] targetWeights;
    private float targetBias;
    private final long seed;
    private int kills;
    private int deaths;
    private float value;

    private transient HrmWeights weights;
    private transient float rewardSum;
    private transient int rewardCount;
    private transient long lastLogTime;

    public SpeciesBrain(ResourceLocation speciesId, long seed) {
        this.speciesId = speciesId;
        this.seed = seed;
        this.h = new float[H_DIM];
        this.targetWeights = new float[HrmWeights.X_DIM];
        Random random = new Random(seed ^ 0x9E3779B97F4A7C15L);
        for (int i = 0; i < h.length; i++) {
            h[i] = (random.nextFloat() - 0.5f) * 0.15f;
        }
        for (int i = 0; i < targetWeights.length; i++) {
            targetWeights[i] = (random.nextFloat() - 0.5f) * 0.1f;
        }
        targetBias = (random.nextFloat() - 0.5f) * 0.05f;
    }

    public ResourceLocation speciesId() {
        return speciesId;
    }

    public float[] highState() {
        return h;
    }

    public int kills() {
        return kills;
    }

    public int deaths() {
        return deaths;
    }

    public float value() {
        return value;
    }

    public long seed() {
        return seed;
    }

    public HrmWeights weights() {
        if (weights == null) {
            weights = HrmWeights.create(seed);
        }
        return weights;
    }

    public void recordKill() {
        kills++;
        nudge(IDX_AGGRESSION, 0.06f);
        nudge(IDX_ADVANCE, 0.03f);
        nudge(IDX_FOCUS, 0.02f);
        nudge(IDX_CAUTION, -0.02f);
    }

    public void recordDeath() {
        deaths++;
        nudge(IDX_CAUTION, 0.06f);
        nudge(IDX_KITE, 0.04f);
        nudge(IDX_COORDINATION, 0.03f);
        nudge(IDX_AGGRESSION, 0.03f);
    }

    public void nudge(int idx, float delta) {
        h[idx] = clamp(h[idx] + delta, -1.0f, 1.0f);
    }

    public void applyReward(float[] l, float[] x, float reward, float valueRate, float learningRate) {
        if (l == null || x == null) {
            return;
        }
        float scaled = clamp(reward, -1.0f, 1.0f);
        float advantage = scaled - value;
        value = clamp(value + valueRate * advantage, -1.0f, 1.0f);
        int lLen = l.length;
        int xLen = x.length;
        for (int i = 0; i < h.length; i++) {
            float signal = 0.65f * l[i % lLen] + 0.35f * x[i % xLen];
            h[i] = clamp(h[i] + learningRate * advantage * signal, -1.0f, 1.0f);
        }
    }

    public float scoreTarget(float[] x) {
        if (x == null) {
            return 0.0f;
        }
        float sum = targetBias;
        for (int i = 0; i < targetWeights.length && i < x.length; i++) {
            sum += targetWeights[i] * x[i];
        }
        return sum;
    }

    public void updateTargetWeights(float[] x, float reward, float learningRate) {
        if (x == null || learningRate <= 0.0f) {
            return;
        }
        float scaled = clamp(reward, -1.0f, 1.0f);
        for (int i = 0; i < targetWeights.length && i < x.length; i++) {
            targetWeights[i] = clamp(targetWeights[i] + learningRate * scaled * x[i], -2.0f, 2.0f);
        }
        targetBias = clamp(targetBias + learningRate * scaled * 0.2f, -1.0f, 1.0f);
    }

    public void recordReward(float reward, long gameTime, boolean logEnabled, int logIntervalTicks) {
        rewardSum += reward;
        rewardCount++;
        if (!logEnabled) {
            return;
        }
        if (gameTime - lastLogTime < logIntervalTicks) {
            return;
        }
        float avg = rewardCount > 0 ? rewardSum / rewardCount : 0.0f;
        HrmBrainMod.LOGGER.info("[HRM] {} avgReward={} kills={} deaths={}", speciesId, String.format("%.4f", avg), kills, deaths);
        rewardSum = 0.0f;
        rewardCount = 0;
        lastLogTime = gameTime;
    }

    public void applyHighLevelUpdate(float[] l, float learningRate) {
        HrmWeights w = weights();
        for (int j = 0; j < h.length; j++) {
            float sum = 0.72f * h[j] + w.hBias[j];
            float gateSum = w.hGateBias[j];
            float[] row = w.hFromL[j];
            for (int i = 0; i < row.length; i++) {
                sum += row[i] * l[i];
                gateSum += w.hGateFromL[j][i] * l[i];
            }
            float candidate = (float) Math.tanh(sum);
            float gate = HrmMath.sigmoid(gateSum);
            h[j] = lerp(h[j], candidate, learningRate * gate);
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", speciesId.toString());
        tag.putInt("kills", kills);
        tag.putInt("deaths", deaths);
        tag.putLong("seed", seed);
        tag.putFloat("value", value);
        ListTag hTag = new ListTag();
        for (float v : h) {
            hTag.add(net.minecraft.nbt.FloatTag.valueOf(v));
        }
        tag.put("h", hTag);
        ListTag tTag = new ListTag();
        for (float v : targetWeights) {
            tTag.add(net.minecraft.nbt.FloatTag.valueOf(v));
        }
        tag.put("targetW", tTag);
        tag.putFloat("targetB", targetBias);
        return tag;
    }

    public static SpeciesBrain load(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.parse(tag.getString("id"));
        long seed = tag.contains("seed", Tag.TAG_LONG) ? tag.getLong("seed") : id.hashCode();
        SpeciesBrain brain = new SpeciesBrain(id, seed);
        brain.kills = tag.getInt("kills");
        brain.deaths = tag.getInt("deaths");
        if (tag.contains("value", Tag.TAG_FLOAT)) {
            brain.value = tag.getFloat("value");
        }
        if (tag.contains("h", Tag.TAG_LIST)) {
            ListTag list = tag.getList("h", Tag.TAG_FLOAT);
            for (int i = 0; i < Math.min(list.size(), brain.h.length); i++) {
                brain.h[i] = list.getFloat(i);
            }
        }
        if (tag.contains("targetW", Tag.TAG_LIST)) {
            ListTag list = tag.getList("targetW", Tag.TAG_FLOAT);
            for (int i = 0; i < Math.min(list.size(), brain.targetWeights.length); i++) {
                brain.targetWeights[i] = list.getFloat(i);
            }
        }
        if (tag.contains("targetB", Tag.TAG_FLOAT)) {
            brain.targetBias = tag.getFloat("targetB");
        }
        return brain;
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * clamp(t, 0.0f, 1.0f);
    }
}
