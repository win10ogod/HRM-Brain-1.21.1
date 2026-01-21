package com.tews.hrmbrain.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public record HrmRewardContext(ServerLevel level, Mob mob, LivingEntity target, float baseReward) {
}
