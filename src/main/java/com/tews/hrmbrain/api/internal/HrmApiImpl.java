package com.tews.hrmbrain.api.internal;

import java.util.Optional;

import com.tews.hrmbrain.api.HrmApi;
import com.tews.hrmbrain.api.HrmRewardHook;
import com.tews.hrmbrain.api.HrmSpeciesInfo;
import com.tews.hrmbrain.api.HrmTargetFilter;
import com.tews.hrmbrain.api.HrmTargetScoreHook;
import com.tews.hrmbrain.api.HrmWeaponScoreHook;
import com.tews.hrmbrain.brain.SpeciesBrain;
import com.tews.hrmbrain.brain.SpeciesBrainData;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

public final class HrmApiImpl implements HrmApi {
    @Override
    public void registerRewardHook(HrmRewardHook hook) {
        HrmHookRegistry.registerRewardHook(hook);
    }

    @Override
    public void registerTargetScoreHook(HrmTargetScoreHook hook) {
        HrmHookRegistry.registerTargetScoreHook(hook);
    }

    @Override
    public void registerTargetFilter(HrmTargetFilter filter) {
        HrmHookRegistry.registerTargetFilter(filter);
    }

    @Override
    public void registerWeaponScoreHook(HrmWeaponScoreHook hook) {
        HrmHookRegistry.registerWeaponScoreHook(hook);
    }

    @Override
    public Optional<HrmSpeciesInfo> getSpeciesInfo(ServerLevel level, ResourceLocation speciesId) {
        if (level == null || speciesId == null) {
            return Optional.empty();
        }
        SpeciesBrain brain = SpeciesBrainData.get(level).get(speciesId);
        if (brain == null) {
            return Optional.empty();
        }
        float[] copy = brain.highState().clone();
        return Optional.of(new HrmSpeciesInfo(brain.speciesId(), brain.kills(), brain.deaths(), brain.value(), copy));
    }
}
