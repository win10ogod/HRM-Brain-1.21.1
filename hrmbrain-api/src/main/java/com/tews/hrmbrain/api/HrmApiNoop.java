package com.tews.hrmbrain.api;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

final class HrmApiNoop implements HrmApi {
    @Override
    public void registerRewardHook(HrmRewardHook hook) {
    }

    @Override
    public void registerTargetScoreHook(HrmTargetScoreHook hook) {
    }

    @Override
    public void registerTargetFilter(HrmTargetFilter filter) {
    }

    @Override
    public void registerWeaponScoreHook(HrmWeaponScoreHook hook) {
    }

    @Override
    public Optional<HrmSpeciesInfo> getSpeciesInfo(ServerLevel level, ResourceLocation speciesId) {
        return Optional.empty();
    }
}
