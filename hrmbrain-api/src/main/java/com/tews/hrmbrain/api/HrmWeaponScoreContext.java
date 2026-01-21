package com.tews.hrmbrain.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public record HrmWeaponScoreContext(ServerLevel level, Mob mob, ItemStack stack, float baseScore) {
}
