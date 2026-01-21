package com.tews.hrmbrain.api.internal;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.tews.hrmbrain.api.HrmRewardContext;
import com.tews.hrmbrain.api.HrmRewardHook;
import com.tews.hrmbrain.api.HrmTargetFilter;
import com.tews.hrmbrain.api.HrmTargetScoreContext;
import com.tews.hrmbrain.api.HrmTargetScoreHook;
import com.tews.hrmbrain.api.HrmWeaponScoreContext;
import com.tews.hrmbrain.api.HrmWeaponScoreHook;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public final class HrmHookRegistry {
    private static final List<HrmRewardHook> REWARD_HOOKS = new CopyOnWriteArrayList<>();
    private static final List<HrmTargetScoreHook> TARGET_SCORE_HOOKS = new CopyOnWriteArrayList<>();
    private static final List<HrmTargetFilter> TARGET_FILTERS = new CopyOnWriteArrayList<>();
    private static final List<HrmWeaponScoreHook> WEAPON_SCORE_HOOKS = new CopyOnWriteArrayList<>();

    private HrmHookRegistry() {}

    public static void registerRewardHook(HrmRewardHook hook) {
        if (hook != null) {
            REWARD_HOOKS.add(hook);
        }
    }

    public static void registerTargetScoreHook(HrmTargetScoreHook hook) {
        if (hook != null) {
            TARGET_SCORE_HOOKS.add(hook);
        }
    }

    public static void registerTargetFilter(HrmTargetFilter filter) {
        if (filter != null) {
            TARGET_FILTERS.add(filter);
        }
    }

    public static void registerWeaponScoreHook(HrmWeaponScoreHook hook) {
        if (hook != null) {
            WEAPON_SCORE_HOOKS.add(hook);
        }
    }

    public static float applyRewardHooks(ServerLevel level, Mob mob, LivingEntity target, float baseReward) {
        if (REWARD_HOOKS.isEmpty()) {
            return baseReward;
        }
        float delta = 0.0f;
        HrmRewardContext context = new HrmRewardContext(level, mob, target, baseReward);
        for (HrmRewardHook hook : REWARD_HOOKS) {
            delta += hook.modifyReward(context);
        }
        return baseReward + delta;
    }

    public static boolean allowTarget(ServerLevel level, Mob mob, LivingEntity candidate, float baseScore, float[] features) {
        if (TARGET_FILTERS.isEmpty()) {
            return true;
        }
        HrmTargetScoreContext context = new HrmTargetScoreContext(level, mob, candidate, baseScore, features);
        for (HrmTargetFilter filter : TARGET_FILTERS) {
            if (!filter.allow(context)) {
                return false;
            }
        }
        return true;
    }

    public static float applyTargetScoreHooks(ServerLevel level, Mob mob, LivingEntity candidate, float baseScore, float[] features) {
        if (TARGET_SCORE_HOOKS.isEmpty()) {
            return baseScore;
        }
        float delta = 0.0f;
        HrmTargetScoreContext context = new HrmTargetScoreContext(level, mob, candidate, baseScore, features);
        for (HrmTargetScoreHook hook : TARGET_SCORE_HOOKS) {
            delta += hook.modifyScore(context);
        }
        return baseScore + delta;
    }

    public static float applyWeaponScoreHooks(ServerLevel level, Mob mob, ItemStack stack, float baseScore) {
        if (WEAPON_SCORE_HOOKS.isEmpty()) {
            return baseScore;
        }
        float delta = 0.0f;
        HrmWeaponScoreContext context = new HrmWeaponScoreContext(level, mob, stack, baseScore);
        for (HrmWeaponScoreHook hook : WEAPON_SCORE_HOOKS) {
            delta += hook.modifyScore(context);
        }
        return baseScore + delta;
    }
}
