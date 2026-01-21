package com.tews.hrmbrain.brain;

import java.util.UUID;

import net.minecraft.world.phys.Vec3;

public final class MobBrain {
    public final float[] l = new float[HrmWeights.L_DIM];
    public final float[] lastInput = new float[HrmWeights.X_DIM];
    public static final int PERSONALITY_DIM = 8;
    public final float[] personality = new float[PERSONALITY_DIM];
    public final float[] individualBias = new float[PERSONALITY_DIM];
    public boolean personalityInit = false;
    public int recentDamageTicks = 0;
    public float lastTargetDistance = -1.0f;
    public boolean goalAdded = false;
    public boolean lootGoalAdded = false;
    public long lastAttributeUpdate = 0L;

    public UUID lastTargetId = null;
    public float lastSelfHp = -1.0f;
    public float lastTargetHp = -1.0f;
    public Vec3 lastPos = null;
    public Vec3 lastTargetPos = null;
    public float damageDealt = 0.0f;
    public float damageTaken = 0.0f;
    public int noMoveTicks = 0;
    public int combatTicks = 0;
    public long lastSenseTick = 0L;
    public float cachedCrowd = 0.0f;
    public float cachedFocusShare = 0.0f;
    public int meleeCooldown = 0;
    public int strafeHoldTicks = 0;
    public float strafeDir = 1.0f;
    public long lastPeekTick = 0L;
    public long lastTargetSwitchTick = 0L;
    public float lastWeaponScore = -1.0f;
    public int lastWeaponCheckTick = 0;
}
