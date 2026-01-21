package com.tews.hrmbrain.ai;

import java.util.EnumSet;

import com.tews.hrmbrain.brain.HrmBrainManager;
import com.tews.hrmbrain.config.HrmConfig;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public class HrmLootGoal extends Goal {
    private final Mob mob;
    private ItemEntity targetItem;
    private int nextScanTick = 0;

    public HrmLootGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!HrmConfig.ENABLE_WEAPON_PICKUP.get()) {
            return false;
        }
        if (!mob.isAlive() || !mob.isEffectiveAi()) {
            return false;
        }
        if (mob.getTarget() != null) {
            return false;
        }
        if (!mob.canPickUpLoot()) {
            return false;
        }
        if (mob.tickCount < nextScanTick) {
            return false;
        }
        nextScanTick = mob.tickCount + HrmConfig.WEAPON_SEARCH_INTERVAL.get();
        targetItem = findBestWeapon();
        return targetItem != null;
    }

    @Override
    public boolean canContinueToUse() {
        return targetItem != null && !targetItem.isRemoved() && mob.getTarget() == null && mob.isAlive();
    }

    @Override
    public void start() {
        moveToTarget();
    }

    @Override
    public void tick() {
        moveToTarget();
        if (targetItem != null && mob.distanceTo(targetItem) < 1.3f) {
            // Let vanilla pickup logic handle the actual equip when in range.
            targetItem = null;
        }
    }

    @Override
    public void stop() {
        targetItem = null;
    }

    private void moveToTarget() {
        if (targetItem == null) {
            return;
        }
        mob.getNavigation().moveTo(targetItem, HrmConfig.WEAPON_PICKUP_SPEED.get());
    }

    private ItemEntity findBestWeapon() {
        double range = HrmConfig.WEAPON_PICKUP_RANGE.get();
        AABB box = mob.getBoundingBox().inflate(range);
        float currentScore = HrmBrainManager.getWeaponScore(mob);
        float bestScore = currentScore + 0.1f;
        ItemEntity best = null;
        for (ItemEntity item : mob.level().getEntitiesOfClass(ItemEntity.class, box,
                entity -> !entity.isRemoved() && !entity.hasPickUpDelay())) {
            ItemStack stack = item.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            if (!mob.canHoldItem(stack)) {
                continue;
            }
            float score = HrmBrainManager.getWeaponScore(stack, mob);
            if (score <= 0.0f) {
                continue;
            }
            if (score > bestScore) {
                bestScore = score;
                best = item;
            }
        }
        return best;
    }
}
