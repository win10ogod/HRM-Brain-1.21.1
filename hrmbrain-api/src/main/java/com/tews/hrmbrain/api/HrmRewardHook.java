package com.tews.hrmbrain.api;

@FunctionalInterface
public interface HrmRewardHook {
    float modifyReward(HrmRewardContext context);
}
