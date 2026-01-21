package com.tews.hrmbrain.ai;

import com.tews.hrmbrain.brain.HrmBrainManager;
import com.tews.hrmbrain.brain.MobBrain;
import com.tews.hrmbrain.brain.SpeciesBrain;
import com.tews.hrmbrain.brain.SpeciesBrainData;
import com.tews.hrmbrain.config.HrmConfig;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public class HrmBrainEvents {
    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof Mob mob)) {
            return;
        }
        if (!HrmBrainManager.shouldApplyTo(mob)) {
            return;
        }
        if (!HrmBrainManager.canEngageCombat(mob)) {
            return;
        }
        MobBrain brain = HrmBrainManager.getMobBrain(mob);
        if (brain.goalAdded) {
            return;
        }
        mob.goalSelector.addGoal(2, new HrmCombatGoal(mob, 1.05));
        brain.goalAdded = true;
        if (HrmConfig.ENABLE_WEAPON_PICKUP.get()) {
            mob.setCanPickUpLoot(true);
            if (!brain.lootGoalAdded) {
                mob.goalSelector.addGoal(3, new HrmLootGoal(mob));
                brain.lootGoalAdded = true;
            }
        }
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        float amount = event.getNewDamage();
        if (event.getEntity() instanceof Mob victim && HrmBrainManager.shouldApplyTo(victim)) {
            MobBrain brain = HrmBrainManager.getMobBrain(victim);
            brain.recentDamageTicks = 60;
            brain.damageTaken += amount;
        }
        Entity source = event.getSource().getEntity();
        if (source instanceof Mob attacker && HrmBrainManager.shouldApplyTo(attacker)) {
            MobBrain brain = HrmBrainManager.getMobBrain(attacker);
            brain.damageDealt += amount;
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        if (!HrmBrainManager.shouldApplyTo(mob)) {
            return;
        }
        MobBrain brain = HrmBrainManager.getMobBrain(mob);
        if (brain.recentDamageTicks > 0) {
            brain.recentDamageTicks--;
        }
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        SpeciesBrain species = HrmBrainManager.getSpeciesBrain(level, mob);
        HrmBrainManager.tickAttributes(mob, species, brain);
        if (HrmConfig.ENABLE_WEAPON_PICKUP.get()) {
            int interval = HrmConfig.WEAPON_SEARCH_INTERVAL.get();
            if (mob.tickCount - brain.lastWeaponCheckTick >= interval) {
                brain.lastWeaponCheckTick = mob.tickCount;
                float score = HrmBrainManager.getWeaponScore(mob);
                if (brain.lastWeaponScore >= 0.0f && score > brain.lastWeaponScore + 0.1f) {
                    HrmBrainManager.applyEventReward(mob, species, brain, HrmConfig.WEAPON_UPGRADE_REWARD.get().floatValue());
                    SpeciesBrainData.get(level).markDirty();
                }
                brain.lastWeaponScore = score;
            }
        }
        if (HrmBrainManager.canEngageCombat(mob)) {
            if (mob.getTarget() == null) {
                HrmBrainManager.tryAcquireTarget(level, mob, brain);
            } else {
                HrmBrainManager.maybeSwitchTarget(level, mob, brain);
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim instanceof Mob mob && HrmBrainManager.shouldApplyTo(mob)) {
            MobBrain brain = HrmBrainManager.getMobBrain(mob);
            SpeciesBrain species = HrmBrainManager.getSpeciesBrain(level, mob);
            species.recordDeath();
            HrmBrainManager.applyEventReward(mob, species, brain, -1.0f);
            SpeciesBrainData.get(level).markDirty();
        }
        Entity killer = event.getSource().getEntity();
        if (killer instanceof Mob mob && HrmBrainManager.shouldApplyTo(mob)) {
            MobBrain brain = HrmBrainManager.getMobBrain(mob);
            SpeciesBrain species = HrmBrainManager.getSpeciesBrain(level, mob);
            species.recordKill();
            HrmBrainManager.applyEventReward(mob, species, brain, 1.0f);
            SpeciesBrainData.get(level).markDirty();
        }
        LivingEntity assister = victim.getLastHurtByMob();
        if (assister instanceof Mob mob && mob != killer && HrmBrainManager.shouldApplyTo(mob)) {
            MobBrain brain = HrmBrainManager.getMobBrain(mob);
            SpeciesBrain species = HrmBrainManager.getSpeciesBrain(level, mob);
            HrmBrainManager.applyEventReward(mob, species, brain, 0.4f);
            SpeciesBrainData.get(level).markDirty();
        }
    }
}
