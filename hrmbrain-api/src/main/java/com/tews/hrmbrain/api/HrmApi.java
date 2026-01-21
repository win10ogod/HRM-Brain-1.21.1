package com.tews.hrmbrain.api;

import java.util.Optional;
import java.util.ServiceLoader;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

public interface HrmApi {
    static HrmApi get() {
        return Holder.INSTANCE;
    }

    void registerRewardHook(HrmRewardHook hook);

    void registerTargetScoreHook(HrmTargetScoreHook hook);

    void registerTargetFilter(HrmTargetFilter filter);

    void registerWeaponScoreHook(HrmWeaponScoreHook hook);

    Optional<HrmSpeciesInfo> getSpeciesInfo(ServerLevel level, ResourceLocation speciesId);

    final class Holder {
        private static final HrmApi INSTANCE = load();

        private static HrmApi load() {
            for (HrmApi api : ServiceLoader.load(HrmApi.class)) {
                return api;
            }
            return new HrmApiNoop();
        }

        private Holder() {}
    }
}
