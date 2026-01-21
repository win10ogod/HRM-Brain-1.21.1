package com.tews.hrmbrain.api;

@FunctionalInterface
public interface HrmTargetScoreHook {
    float modifyScore(HrmTargetScoreContext context);
}
