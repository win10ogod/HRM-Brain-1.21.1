package com.tews.hrmbrain.api;

@FunctionalInterface
public interface HrmTargetFilter {
    boolean allow(HrmTargetScoreContext context);
}
