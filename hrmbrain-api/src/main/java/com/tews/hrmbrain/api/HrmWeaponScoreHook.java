package com.tews.hrmbrain.api;

@FunctionalInterface
public interface HrmWeaponScoreHook {
    float modifyScore(HrmWeaponScoreContext context);
}
