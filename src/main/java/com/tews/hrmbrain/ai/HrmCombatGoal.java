package com.tews.hrmbrain.ai;

import com.tews.hrmbrain.brain.HrmBrainManager;
import com.tews.hrmbrain.brain.HrmOutput;
import com.tews.hrmbrain.brain.MobBrain;
import com.tews.hrmbrain.brain.SpeciesBrain;
import com.tews.hrmbrain.brain.SpeciesBrainData;
import com.tews.hrmbrain.config.HrmConfig;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

public class HrmCombatGoal extends Goal {
    private final Mob mob;
    private final double baseSpeed;

    public HrmCombatGoal(Mob mob, double baseSpeed) {
        this.mob = mob;
        this.baseSpeed = baseSpeed;
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() != null && mob.isAlive() && HrmBrainManager.canEngageCombat(mob);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        SpeciesBrain species = HrmBrainManager.getSpeciesBrain(level, mob);
        MobBrain brain = HrmBrainManager.getMobBrain(mob);
        UUID targetId = target.getUUID();
        if (brain.lastTargetId == null || !brain.lastTargetId.equals(targetId)) {
            brain.lastTargetId = targetId;
            brain.damageDealt = 0.0f;
            brain.damageTaken = 0.0f;
            brain.noMoveTicks = 0;
            brain.combatTicks = 0;
            brain.lastPos = mob.position();
            brain.lastSelfHp = mob.getHealth();
            brain.lastTargetHp = target.getHealth();
        }
        brain.combatTicks++;

        HrmOutput output = HrmBrainManager.update(mob, target, species, brain);
        HrmBrainManager.tickAttributes(mob, species, brain);
        if (mob.tickCount % HrmConfig.HIGH_LEVEL_PERIOD.get() == 0) {
            SpeciesBrainData.get(level).markDirty();
        }

        if (brain.lastPos != null) {
            double movedSq = brain.lastPos.distanceToSqr(mob.position());
            if (movedSq < 0.0009) {
                brain.noMoveTicks++;
            } else if (brain.noMoveTicks > 0) {
                brain.noMoveTicks--;
            }
        }
        brain.lastPos = mob.position();

        HrmBrainManager.applyLearning(mob, target, species, brain, output);

        mob.getLookControl().setLookAt(target, 30.0f, 30.0f);

        if (brain.meleeCooldown > 0) {
            brain.meleeCooldown--;
        }

        double dist = mob.distanceTo(target);
        double desired = output.desiredDistance();
        double speed = baseSpeed * (0.85 + output.aggression() * 0.3 + output.adapt() * 0.15);

        if (output.retreat()) {
            Vec3 away = mob.position().subtract(target.position()).normalize();
            Vec3 dest = mob.position().add(away.scale(Math.max(3.0, desired)));
            mob.getNavigation().moveTo(dest.x, dest.y, dest.z, speed * HrmConfig.RETREAT_SPEED_MULTIPLIER.get());
            return;
        }

        if (dist > desired || !mob.getSensing().hasLineOfSight(target)) {
            mob.getNavigation().moveTo(target, speed);
            return;
        }

        float forward = output.advance() > 0.5f ? 0.45f : 0.0f;
        float strafe = output.strafe() * (0.55f + 0.25f * output.coordination());

        if (HrmConfig.ENABLE_HUMAN_LIKE_MOVEMENT.get()) {
            float targetLooking = brain.lastInput.length > 15 ? brain.lastInput[15] : 0.0f;
            if (brain.strafeHoldTicks <= 0) {
                brain.strafeHoldTicks = HrmConfig.HUMAN_STRAFE_HOLD_TICKS.get();
                brain.strafeDir = mob.getRandom().nextBoolean() ? 1.0f : -1.0f;
            } else {
                brain.strafeHoldTicks--;
            }
            strafe = Math.abs(strafe) * brain.strafeDir;

            if (targetLooking > 0.7f && output.caution() > 0.55f) {
                forward *= (1.0f - HrmConfig.HUMAN_LOOK_FORWARD_PENALTY.get().floatValue());
                strafe *= HrmConfig.HUMAN_LOOK_STRAFE_BOOST.get().floatValue();
            } else if (targetLooking < 0.35f && output.aggression() > 0.6f) {
                forward += 0.2f;
            }
            if (output.adapt() > 0.75f && (brain.noMoveTicks > 10 || brain.combatTicks % 35 == 0)) {
                Vec3 toTarget = target.position().subtract(mob.position()).normalize();
                Vec3 perp = new Vec3(-toTarget.z, 0, toTarget.x).normalize();
                if (targetLooking > 0.5f) {
                    perp = perp.scale(-1);
                } else if (output.strafe() < 0.0f) {
                    perp = perp.scale(-1);
                }
                long now = mob.level().getGameTime();
                if (now - brain.lastPeekTick > HrmConfig.HUMAN_PEEK_COOLDOWN.get()) {
                    Vec3 dest = mob.position().add(perp.scale(Math.max(2.2, desired * HrmConfig.HUMAN_FLANK_DISTANCE.get())));
                    mob.getNavigation().moveTo(dest.x, dest.y, dest.z, speed);
                    brain.lastPeekTick = now;
                    return;
                }
            }
            if (output.caution() > 0.7f && dist < desired * 0.8f) {
                Vec3 away = mob.position().subtract(target.position()).normalize();
                Vec3 dest = mob.position().add(away.scale(Math.max(1.6, desired * HrmConfig.HUMAN_BACKSTEP_DISTANCE.get())));
                mob.getNavigation().moveTo(dest.x, dest.y, dest.z, speed * 0.9);
                return;
            }
            if (output.aggression() > 0.7f && brain.combatTicks % HrmConfig.HUMAN_BURST_INTERVAL.get() < HrmConfig.HUMAN_BURST_DURATION.get()) {
                forward += 0.3f;
            }
        }

        mob.setSpeed((float) speed);
        mob.getMoveControl().strafe(forward, strafe);

        if (mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target)) {
            if (brain.meleeCooldown <= 0) {
                if (mob.getAttribute(Attributes.ATTACK_DAMAGE) == null) {
                    return;
                }
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(target);
                double atkSpeed = 4.0;
                if (mob.getAttribute(Attributes.ATTACK_SPEED) != null) {
                    atkSpeed = Math.max(0.5, mob.getAttributeValue(Attributes.ATTACK_SPEED));
                }
                brain.meleeCooldown = (int) Math.max(6, 20.0 / atkSpeed);
            }
        }
    }
}
