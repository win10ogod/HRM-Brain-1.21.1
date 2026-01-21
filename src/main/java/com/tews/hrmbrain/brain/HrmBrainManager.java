package com.tews.hrmbrain.brain;

import java.util.Map;
import java.util.WeakHashMap;

import com.tews.hrmbrain.config.HrmConfig;
import com.tews.hrmbrain.api.internal.HrmHookRegistry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.ShieldItem;

public final class HrmBrainManager {
    private static final Map<Mob, MobBrain> MOB_BRAINS = new WeakHashMap<>();
    private static final ResourceLocation SPEED_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "speed");
    private static final ResourceLocation DAMAGE_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "damage");
    private static final ResourceLocation HEALTH_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "health");
    private static final ResourceLocation ARMOR_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "armor");
    private static final ResourceLocation ATTACK_SPEED_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "attack_speed");
    private static final ResourceLocation FOLLOW_RANGE_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "follow_range");
    private static final ResourceLocation KNOCKBACK_RESIST_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath("hrmbrain", "knockback_resist");

    private HrmBrainManager() {}

    public static MobBrain getMobBrain(Mob mob) {
        return MOB_BRAINS.computeIfAbsent(mob, key -> new MobBrain());
    }

    public static SpeciesBrain getSpeciesBrain(ServerLevel level, Mob mob) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        return SpeciesBrainData.get(level).get(id);
    }

    public static boolean shouldApplyTo(Mob mob) {
        if (!HrmConfig.ENABLED.get()) {
            return false;
        }
        if (mob instanceof AgeableMob ageable && ageable.isBaby()) {
            return false;
        }
        if (HrmConfig.HOSTILE_ONLY.get() && mob.getType().getCategory() != MobCategory.MONSTER) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        for (String deny : HrmConfig.ENTITY_DENYLIST.get()) {
            if (id.toString().equals(deny)) {
                return false;
            }
        }
        return true;
    }

    public static boolean canEngageCombat(Mob mob) {
        if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            return true;
        }
        return mob instanceof RangedAttackMob;
    }

    public static HrmOutput update(Mob mob, LivingEntity target, SpeciesBrain species, MobBrain brain) {
        float[] x = buildInput(mob, target, brain);
        HrmWeights w = species.weights();
        int steps = HrmConfig.LOW_LEVEL_STEPS.get();
        float[] l = brain.l;
        float[] h = species.highState();
        ensurePersonality(mob, brain);
        for (int s = 0; s < steps; s++) {
            for (int i = 0; i < l.length; i++) {
                float sum = 0.6f * l[i] + w.lBias[i];
                float gateSum = w.lGateBias[i];
                for (int j = 0; j < x.length; j++) {
                    sum += w.lFromX[i][j] * x[j];
                    gateSum += w.lGateFromX[i][j] * x[j];
                }
                for (int j = 0; j < h.length; j++) {
                    sum += w.lFromH[i][j] * h[j];
                    gateSum += w.lGateFromH[i][j] * h[j];
                }
                float candidate = (float) Math.tanh(sum);
                float gate = HrmMath.sigmoid(gateSum);
                l[i] = HrmMath.lerp(l[i], candidate, gate);
            }
        }

        if (mob.tickCount % HrmConfig.HIGH_LEVEL_PERIOD.get() == 0) {
            species.applyHighLevelUpdate(l, 0.2f);
            float reset = HrmConfig.LOW_STATE_RESET_FACTOR.get().floatValue();
            if (reset < 0.999f) {
                for (int i = 0; i < l.length; i++) {
                    l[i] *= reset;
                }
            }
        }

        float aggression = HrmMath.sigmoid(h[SpeciesBrain.IDX_AGGRESSION] + brain.personality[0] + brain.individualBias[0]);
        float caution = HrmMath.sigmoid(h[SpeciesBrain.IDX_CAUTION] + brain.personality[1] + brain.individualBias[1]);
        float strafe = (float) Math.tanh(h[SpeciesBrain.IDX_STRAFE] + l[2] * 0.6f + brain.personality[2] + brain.individualBias[2]);
        float kite = HrmMath.sigmoid(h[SpeciesBrain.IDX_KITE] + l[3] * 0.5f + brain.personality[3] + brain.individualBias[3]);
        float advance = HrmMath.sigmoid(h[SpeciesBrain.IDX_ADVANCE] + l[4] * 0.4f + brain.personality[4] + brain.individualBias[4]);
        float coordination = HrmMath.sigmoid(h[SpeciesBrain.IDX_COORDINATION] + l[5] * 0.4f + brain.personality[5] + brain.individualBias[5]);
        float focus = HrmMath.sigmoid(h[SpeciesBrain.IDX_FOCUS] + l[6] * 0.4f + brain.personality[6] + brain.individualBias[6]);
        float adapt = HrmMath.sigmoid(h[SpeciesBrain.IDX_ADAPT] + l[7] * 0.4f + brain.personality[7] + brain.individualBias[7]);
        float noise = (mob.getRandom().nextFloat() - 0.5f) * HrmConfig.ACTION_NOISE.get().floatValue();
        if (noise != 0.0f) {
            strafe = HrmMath.clamp(strafe + noise, -1.0f, 1.0f);
            advance = HrmMath.clamp(advance + noise * 0.7f, 0.0f, 1.0f);
        }

        float baseRange = mob instanceof RangedAttackMob ? 8.0f : 2.8f;
        float desiredDistance = baseRange * (1.0f + caution * 0.8f + kite * 0.6f - aggression * 0.4f);
        desiredDistance *= 1.0f + (brain.cachedCrowd * 0.2f * coordination);
        float retreatScore = HrmMath.sigmoid(h[SpeciesBrain.IDX_RETREAT] + l[8] * 0.45f + brain.personality[1] + brain.individualBias[1]);
        boolean retreat = retreatScore > 0.6f;

        return new HrmOutput(aggression, caution, strafe, advance, kite, coordination, focus, adapt, desiredDistance, retreat);
    }

    public static void tickAttributes(Mob mob, SpeciesBrain species, MobBrain brain) {
        if (!HrmConfig.ENABLE_ATTRIBUTE_SCALING.get()) {
            clearModifiers(mob);
            return;
        }
        long gameTime = mob.level().getGameTime();
        if (gameTime - brain.lastAttributeUpdate < 40L) {
            return;
        }
        brain.lastAttributeUpdate = gameTime;
        float power = getSpeciesPower(species);
        float aggression = HrmMath.sigmoid(species.highState()[SpeciesBrain.IDX_AGGRESSION]);
        float caution = HrmMath.sigmoid(species.highState()[SpeciesBrain.IDX_CAUTION]);

        double speedBonus = Math.min(HrmConfig.MAX_SPEED_BONUS.get(), HrmConfig.MAX_SPEED_BONUS.get() * power * (0.6 + 0.7 * aggression));
        double damageBonus = Math.min(HrmConfig.MAX_DAMAGE_BONUS.get(), HrmConfig.MAX_DAMAGE_BONUS.get() * power * (0.6 + 0.8 * aggression));
        double healthBonus = Math.min(HrmConfig.MAX_HEALTH_BONUS.get(), HrmConfig.MAX_HEALTH_BONUS.get() * power * (0.5 + 0.5 * caution));
        double armorBonus = Math.min(HrmConfig.MAX_ARMOR_BONUS.get(), HrmConfig.MAX_ARMOR_BONUS.get() * power * (0.4 + 0.7 * caution));
        double attackSpeedBonus = Math.min(HrmConfig.MAX_ATTACK_SPEED_BONUS.get(), HrmConfig.MAX_ATTACK_SPEED_BONUS.get() * power * (0.5 + 0.7 * aggression));
        double followRangeBonus = Math.min(HrmConfig.MAX_FOLLOW_RANGE_BONUS.get(), HrmConfig.MAX_FOLLOW_RANGE_BONUS.get() * power * (0.5 + 0.5 * aggression));
        double knockbackBonus = Math.min(HrmConfig.MAX_KNOCKBACK_RESIST_BONUS.get(), HrmConfig.MAX_KNOCKBACK_RESIST_BONUS.get() * power * (0.4 + 0.6 * caution));

        double prevMax = mob.getMaxHealth();
        applyModifier(mob.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MODIFIER_ID, speedBonus);
        applyModifier(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_MODIFIER_ID, damageBonus);
        applyModifier(mob.getAttribute(Attributes.MAX_HEALTH), HEALTH_MODIFIER_ID, healthBonus);
        applyModifier(mob.getAttribute(Attributes.ARMOR), ARMOR_MODIFIER_ID, armorBonus);
        applyModifier(mob.getAttribute(Attributes.ATTACK_SPEED), ATTACK_SPEED_MODIFIER_ID, attackSpeedBonus);
        applyModifier(mob.getAttribute(Attributes.FOLLOW_RANGE), FOLLOW_RANGE_MODIFIER_ID, followRangeBonus);
        applyModifier(mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE), KNOCKBACK_RESIST_MODIFIER_ID, knockbackBonus);
        double newMax = mob.getMaxHealth();
        if (newMax != prevMax) {
            float health = mob.getHealth();
            if (health > newMax) {
                mob.setHealth((float) newMax);
            } else if (newMax > prevMax && health >= prevMax - 0.1f) {
                mob.setHealth((float) newMax);
            }
        }
    }

    private static void clearModifiers(Mob mob) {
        removeModifier(mob.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MODIFIER_ID);
        removeModifier(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_MODIFIER_ID);
        removeModifier(mob.getAttribute(Attributes.MAX_HEALTH), HEALTH_MODIFIER_ID);
        removeModifier(mob.getAttribute(Attributes.ARMOR), ARMOR_MODIFIER_ID);
        removeModifier(mob.getAttribute(Attributes.ATTACK_SPEED), ATTACK_SPEED_MODIFIER_ID);
        removeModifier(mob.getAttribute(Attributes.FOLLOW_RANGE), FOLLOW_RANGE_MODIFIER_ID);
        removeModifier(mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE), KNOCKBACK_RESIST_MODIFIER_ID);
    }

    private static void removeModifier(AttributeInstance instance, ResourceLocation id) {
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
    }

    public static void applyLearning(Mob mob, LivingEntity target, SpeciesBrain species, MobBrain brain, HrmOutput output) {
        float reward = computeReward(mob, target, brain, output);
        if (mob.level() instanceof ServerLevel level) {
            reward = HrmHookRegistry.applyRewardHooks(level, mob, target, reward);
        }
        reward *= HrmConfig.REWARD_SCALE.get().floatValue();
        reward = HrmMath.clamp(reward, -1.0f, 1.0f);
        species.applyReward(brain.l, brain.lastInput, reward, HrmConfig.VALUE_RATE.get().floatValue(), HrmConfig.LEARNING_RATE.get().floatValue());
        species.updateTargetWeights(brain.lastInput, reward, HrmConfig.TARGET_LEARNING_RATE.get().floatValue());
        species.recordReward(reward, mob.level().getGameTime(), HrmConfig.LOG_REWARD.get(), HrmConfig.LOG_REWARD_INTERVAL.get());
        applyIndividualLearning(brain, reward);
        brain.damageDealt = 0.0f;
        brain.damageTaken = 0.0f;
        brain.lastSelfHp = mob.getHealth();
        brain.lastTargetHp = target.getHealth();
    }

    public static void applyEventReward(Mob mob, SpeciesBrain species, MobBrain brain, float reward) {
        float scaled = HrmMath.clamp(reward * HrmConfig.REWARD_SCALE.get().floatValue(), -1.0f, 1.0f);
        species.applyReward(brain.l, brain.lastInput, scaled, HrmConfig.VALUE_RATE.get().floatValue(), HrmConfig.LEARNING_RATE.get().floatValue());
        species.updateTargetWeights(brain.lastInput, scaled, HrmConfig.TARGET_LEARNING_RATE.get().floatValue());
        species.recordReward(scaled, mob.level().getGameTime(), HrmConfig.LOG_REWARD.get(), HrmConfig.LOG_REWARD_INTERVAL.get());
        applyIndividualLearning(brain, scaled);
    }

    public static float getSpeciesPower(SpeciesBrain species) {
        int total = species.kills() + species.deaths();
        int threshold = HrmConfig.LEVELING_THRESHOLD.get();
        return HrmMath.clamp(total / (float) threshold, 0.0f, 1.0f);
    }

    private static void applyModifier(AttributeInstance instance, ResourceLocation id, double bonus) {
        if (instance == null) {
            return;
        }
        if (bonus <= 0.0) {
            instance.removeModifier(id);
            return;
        }
        instance.addOrUpdateTransientModifier(new AttributeModifier(id, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static float[] buildInput(Mob mob, LivingEntity target, MobBrain brain) {
        float[] x = new float[HrmWeights.X_DIM];
        double follow = safeAttributeValue(mob, Attributes.FOLLOW_RANGE, 16.0);
        float dist = (float) mob.distanceTo(target);
        float distNorm = (float) Math.min(1.0, dist / Math.max(1.0, follow));
        float selfHp = mob.getHealth() / Math.max(1.0f, mob.getMaxHealth());
        float targetHp = target.getHealth() / Math.max(1.0f, target.getMaxHealth());
        float los = mob.getSensing().hasLineOfSight(target) ? 1.0f : 0.0f;
        float recentDamage = brain.recentDamageTicks > 0 ? 1.0f : 0.0f;
        float distDelta;
        if (brain.lastTargetDistance < 0.0f) {
            distDelta = 0.0f;
        } else {
            distDelta = HrmMath.clamp((brain.lastTargetDistance - dist) / Math.max(1.0f, (float) follow), -1.0f, 1.0f);
        }
        brain.lastTargetDistance = dist;
        float ranged = mob instanceof RangedAttackMob ? 1.0f : 0.0f;
        float onGround = mob.onGround() ? 1.0f : 0.0f;
        float targetIsPlayer = target instanceof Player ? 1.0f : 0.0f;
        float verticalNorm = HrmMath.clamp((float) ((target.getY() - mob.getY()) / 6.0), -1.0f, 1.0f);
        float inWater = mob.isInWaterOrBubble() ? 1.0f : 0.0f;
        float onFire = mob.isOnFire() ? 1.0f : 0.0f;
        float targetSpeed = 0.0f;
        if (brain.lastTargetPos != null) {
            double d = brain.lastTargetPos.distanceToSqr(target.position());
            targetSpeed = (float) Math.min(1.0, Math.sqrt(d) * 2.0);
        }
        brain.lastTargetPos = target.position();
        float targetLooking = 0.0f;
        if (target != null) {
            net.minecraft.world.phys.Vec3 toMob = mob.position().subtract(target.position()).normalize();
            net.minecraft.world.phys.Vec3 look = target.getLookAngle().normalize();
            targetLooking = HrmMath.clamp((float) ((look.dot(toMob) + 1.0) * 0.5), 0.0f, 1.0f);
        }
        if (HrmConfig.ENABLE_THREAT_ASSESSMENT.get()) {
            updateGroupSense(mob, target, brain);
        } else {
            brain.cachedCrowd = 0.0f;
            brain.cachedFocusShare = 0.0f;
        }

        x[0] = distNorm;
        x[1] = selfHp;
        x[2] = targetHp;
        x[3] = los;
        x[4] = recentDamage;
        x[5] = distDelta;
        x[6] = ranged;
        x[7] = onGround;
        x[8] = targetIsPlayer;
        x[9] = HrmConfig.ENABLE_THREAT_ASSESSMENT.get() ? verticalNorm : 0.0f;
        x[10] = inWater;
        x[11] = onFire;
        x[12] = brain.cachedCrowd;
        x[13] = brain.cachedFocusShare;
        x[14] = HrmConfig.ENABLE_THREAT_ASSESSMENT.get() ? targetSpeed : 0.0f;
        x[15] = HrmConfig.ENABLE_THREAT_ASSESSMENT.get() ? targetLooking : 0.0f;
        x[16] = weaponPower(mob);
        x[17] = weaponPower(target);
        x[18] = hasShield(mob) ? 1.0f : 0.0f;
        x[19] = hasShield(target) ? 1.0f : 0.0f;
        System.arraycopy(x, 0, brain.lastInput, 0, x.length);
        return x;
    }

    private static float computeReward(Mob mob, LivingEntity target, MobBrain brain, HrmOutput output) {
        float reward = 0.0f;
        float targetMax = Math.max(1.0f, target.getMaxHealth());
        float selfMax = Math.max(1.0f, mob.getMaxHealth());
        float damageScore = brain.damageDealt / targetMax;
        float takenScore = brain.damageTaken / selfMax;
        reward += 1.25f * damageScore;
        reward -= 1.05f * takenScore;

        if (brain.lastTargetHp >= 0.0f) {
            float deltaTarget = (brain.lastTargetHp - target.getHealth()) / targetMax;
        reward += 0.7f * deltaTarget;
        }
        if (brain.lastSelfHp >= 0.0f) {
            float deltaSelf = (brain.lastSelfHp - mob.getHealth()) / selfMax;
            reward -= 0.95f * deltaSelf;
        }

        float desired = output.desiredDistance();
        float dist = (float) mob.distanceTo(target);
        float distScore = 1.0f - Math.abs(dist - desired) / Math.max(1.0f, desired);
        distScore = HrmMath.clamp(distScore, -1.0f, 1.0f);
        reward += 0.08f * distScore;
        reward += mob.getSensing().hasLineOfSight(target) ? 0.03f : -0.04f;

        reward += 0.05f * brain.lastInput[5];
        if (brain.damageDealt > 0.0f) {
            reward += 0.05f;
        } else if (brain.combatTicks > 40) {
            reward -= 0.03f;
        }

        reward -= 0.012f;

        if (brain.noMoveTicks > 20) {
            reward -= 0.04f;
        }
        if (brain.noMoveTicks > 80) {
            reward -= 0.07f;
        }

        if (brain.lastInput[8] > 0.5f) {
            reward += 0.04f;
        }
        reward -= 0.03f * brain.lastInput[10];
        reward -= 0.06f * brain.lastInput[11];
        if (HrmConfig.ENABLE_THREAT_ASSESSMENT.get()) {
            reward -= 0.02f * Math.abs(brain.lastInput[9]);
            reward -= 0.05f * brain.lastInput[12];
            reward += 0.04f * brain.lastInput[13];
            reward += 0.02f * brain.lastInput[14] * HrmMath.clamp(brain.lastInput[5], 0.0f, 1.0f);
            float flank = dist < desired * 1.2f ? (1.0f - brain.lastInput[15]) : 0.0f;
            reward += 0.03f * flank;
        }
        return reward;
    }

    private static void updateGroupSense(Mob mob, LivingEntity target, MobBrain brain) {
        long time = mob.level().getGameTime();
        if (time - brain.lastSenseTick < 10L) {
            return;
        }
        brain.lastSenseTick = time;
        int allies = 0;
        int alliesClose = 0;
        int alliesFocus = 0;
        double range = 12.0;
        double close = 4.0;
        for (Mob other : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(range), e -> e != mob && e.isAlive() && e.getType() == mob.getType())) {
            allies++;
            if (other.distanceTo(mob) < close) {
                alliesClose++;
            }
            if (other.getTarget() == target) {
                alliesFocus++;
            }
            if (allies > 12) {
                break;
            }
        }
        brain.cachedCrowd = HrmMath.clamp(alliesClose / 4.0f, 0.0f, 1.0f);
        brain.cachedFocusShare = allies > 0 ? HrmMath.clamp(alliesFocus / (float) allies, 0.0f, 1.0f) : 0.0f;
    }

    private static float[] buildTargetFeatures(Mob mob, LivingEntity target, MobBrain brain) {
        float[] x = new float[HrmWeights.X_DIM];
        double follow = safeAttributeValue(mob, Attributes.FOLLOW_RANGE, 16.0);
        float dist = (float) mob.distanceTo(target);
        float distNorm = (float) Math.min(1.0, dist / Math.max(1.0, follow));
        float selfHp = mob.getHealth() / Math.max(1.0f, mob.getMaxHealth());
        float targetHp = target.getHealth() / Math.max(1.0f, target.getMaxHealth());
        float los = mob.getSensing().hasLineOfSight(target) ? 1.0f : 0.0f;
        float recentDamage = brain.recentDamageTicks > 0 ? 1.0f : 0.0f;
        float distDelta = 0.0f;
        float ranged = mob instanceof RangedAttackMob ? 1.0f : 0.0f;
        float onGround = mob.onGround() ? 1.0f : 0.0f;
        float targetIsPlayer = target instanceof Player ? 1.0f : 0.0f;
        float verticalNorm = HrmMath.clamp((float) ((target.getY() - mob.getY()) / 6.0), -1.0f, 1.0f);
        float inWater = mob.isInWaterOrBubble() ? 1.0f : 0.0f;
        float onFire = mob.isOnFire() ? 1.0f : 0.0f;
        float targetSpeed = 0.0f;
        float targetLooking = 0.0f;
        net.minecraft.world.phys.Vec3 toMob = mob.position().subtract(target.position()).normalize();
        net.minecraft.world.phys.Vec3 look = target.getLookAngle().normalize();
        targetLooking = HrmMath.clamp((float) ((look.dot(toMob) + 1.0) * 0.5), 0.0f, 1.0f);

        x[0] = distNorm;
        x[1] = selfHp;
        x[2] = targetHp;
        x[3] = los;
        x[4] = recentDamage;
        x[5] = distDelta;
        x[6] = ranged;
        x[7] = onGround;
        x[8] = targetIsPlayer;
        x[9] = verticalNorm;
        x[10] = inWater;
        x[11] = onFire;
        x[12] = brain.cachedCrowd;
        x[13] = brain.cachedFocusShare;
        x[14] = targetSpeed;
        x[15] = targetLooking;
        x[16] = weaponPower(mob);
        x[17] = weaponPower(target);
        x[18] = hasShield(mob) ? 1.0f : 0.0f;
        x[19] = hasShield(target) ? 1.0f : 0.0f;
        return x;
    }

    private static void ensurePersonality(Mob mob, MobBrain brain) {
        if (brain.personalityInit) {
            return;
        }
        long seed = mob.getUUID().getMostSignificantBits() ^ mob.getUUID().getLeastSignificantBits();
        java.util.Random random = new java.util.Random(seed ^ 0xC11C5EEDL);
        float strength = HrmConfig.PERSONALITY_STRENGTH.get().floatValue();
        for (int i = 0; i < brain.personality.length; i++) {
            brain.personality[i] = (random.nextFloat() - 0.5f) * 2.0f * strength;
            brain.individualBias[i] = 0.0f;
        }
        brain.personalityInit = true;
    }

    private static void applyIndividualLearning(MobBrain brain, float reward) {
        float rate = HrmConfig.INDIVIDUAL_LEARNING_RATE.get().floatValue();
        if (rate <= 0.0f) {
            return;
        }
        float[] l = brain.l;
        float[] x = brain.lastInput;
        for (int i = 0; i < brain.individualBias.length; i++) {
            float signal = 0.6f * l[i % l.length] + 0.4f * x[i % x.length];
            brain.individualBias[i] = HrmMath.clamp(brain.individualBias[i] + rate * reward * signal, -0.8f, 0.8f);
        }
    }

    public static float getWeaponScore(LivingEntity entity) {
        return getWeaponScore(entity.getMainHandItem(), entity);
    }

    public static float getWeaponScore(ItemStack stack, LivingEntity entity) {
        if (stack.isEmpty()) {
            return 0.0f;
        }
        double base = 0.0;
        AttributeInstance instance = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (instance != null) {
            base = instance.getBaseValue();
        }
        ItemAttributeModifiers modifiers = stack.getAttributeModifiers();
        double attack = modifiers.compute(base, EquipmentSlot.MAINHAND);
        if (stack.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) {
            attack += 2.0;
        }
        float score = (float) Math.max(0.0, attack);
        if (entity instanceof Mob mob && entity.level() instanceof ServerLevel level) {
            score = HrmHookRegistry.applyWeaponScoreHooks(level, mob, stack, score);
        }
        return score;
    }

    private static float weaponPower(LivingEntity entity) {
        float score = getWeaponScore(entity);
        return HrmMath.clamp(score / 12.0f, 0.0f, 1.0f);
    }

    private static boolean hasShield(LivingEntity entity) {
        return entity.getMainHandItem().getItem() instanceof ShieldItem
                || entity.getOffhandItem().getItem() instanceof ShieldItem;
    }

    public static void tryAcquireTarget(ServerLevel level, Mob mob, MobBrain brain) {
        if (!HrmConfig.ENABLE_PROACTIVE_COMBAT.get() && !HrmConfig.ENABLE_FULL_HRM_CONTROL.get()) {
            return;
        }
        if (!canEngageCombat(mob)) {
            return;
        }
        if (mob.getTarget() != null) {
            return;
        }
        if (!mob.isEffectiveAi()) {
            return;
        }
        double range = Math.max(8.0, safeAttributeValue(mob, Attributes.FOLLOW_RANGE, 16.0) * HrmConfig.PROACTIVE_RANGE_MULTIPLIER.get());
        AABB box = mob.getBoundingBox().inflate(range);
        LivingEntity best = null;
        double bestScore = -1.0e9;
        SpeciesBrain species = getSpeciesBrain(level, mob);
        boolean useHrm = HrmConfig.ENABLE_HRM_TARGETING.get() || HrmConfig.ENABLE_FULL_HRM_CONTROL.get();
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != mob && e.isAlive())) {
            if (candidate == mob) {
                continue;
            }
            if (candidate.getType() == mob.getType()) {
                continue;
            }
            if (mob.isAlliedTo(candidate)) {
                continue;
            }
            if (candidate instanceof Player player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            double dist = mob.distanceTo(candidate);
            if (dist > range) {
                continue;
            }
            double score;
            if (useHrm) {
                float[] features = buildTargetFeatures(mob, candidate, brain);
                if (!HrmHookRegistry.allowTarget(level, mob, candidate, 0.0f, features)) {
                    continue;
                }
                score = species.scoreTarget(features);
                score = HrmHookRegistry.applyTargetScoreHooks(level, mob, candidate, (float) score, features);
            } else if (HrmConfig.ENABLE_THREAT_ASSESSMENT.get()) {
                LivingEntity lastHurt = mob.getLastHurtByMob();
                score = threatScore(mob, candidate, dist, range, lastHurt);
            } else {
                score = range - dist;
            }
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        if (best != null) {
            mob.setTarget(best);
        }
    }

    public static void maybeSwitchTarget(ServerLevel level, Mob mob, MobBrain brain) {
        if (!HrmConfig.ENABLE_TARGET_SWITCHING.get() && !HrmConfig.ENABLE_FULL_HRM_CONTROL.get()) {
            return;
        }
        if (!canEngageCombat(mob)) {
            return;
        }
        LivingEntity current = mob.getTarget();
        if (current == null || !current.isAlive()) {
            return;
        }
        long time = level.getGameTime();
        if (time - brain.lastTargetSwitchTick < HrmConfig.TARGET_SWITCH_INTERVAL.get()) {
            return;
        }
        brain.lastTargetSwitchTick = time;

        double range = Math.max(8.0, mob.getAttributeValue(Attributes.FOLLOW_RANGE) * HrmConfig.PROACTIVE_RANGE_MULTIPLIER.get());
        SpeciesBrain species = getSpeciesBrain(level, mob);
        double currentScore;
        boolean useHrm = HrmConfig.ENABLE_HRM_TARGETING.get() || HrmConfig.ENABLE_FULL_HRM_CONTROL.get();
        if (useHrm) {
            float[] features = buildTargetFeatures(mob, current, brain);
            if (!HrmHookRegistry.allowTarget(level, mob, current, 0.0f, features)) {
                return;
            }
            currentScore = species.scoreTarget(features);
            currentScore = HrmHookRegistry.applyTargetScoreHooks(level, mob, current, (float) currentScore, features);
        } else if (HrmConfig.ENABLE_THREAT_ASSESSMENT.get()) {
            LivingEntity lastHurt = mob.getLastHurtByMob();
            currentScore = threatScore(mob, current, mob.distanceTo(current), range, lastHurt);
        } else {
            currentScore = range - mob.distanceTo(current);
        }
        LivingEntity best = current;
        double bestScore = currentScore;
        AABB box = mob.getBoundingBox().inflate(range);
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != mob && e.isAlive())) {
            if (candidate == mob) {
                continue;
            }
            if (candidate.getType() == mob.getType()) {
                continue;
            }
            if (mob.isAlliedTo(candidate)) {
                continue;
            }
            if (candidate instanceof Player player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            double dist = mob.distanceTo(candidate);
            if (dist > range) {
                continue;
            }
            double score;
            if (useHrm) {
                float[] features = buildTargetFeatures(mob, candidate, brain);
                if (!HrmHookRegistry.allowTarget(level, mob, candidate, 0.0f, features)) {
                    continue;
                }
                score = species.scoreTarget(features);
                score = HrmHookRegistry.applyTargetScoreHooks(level, mob, candidate, (float) score, features);
            } else if (HrmConfig.ENABLE_THREAT_ASSESSMENT.get()) {
                LivingEntity lastHurt = mob.getLastHurtByMob();
                score = threatScore(mob, candidate, dist, range, lastHurt);
            } else {
                score = range - dist;
            }
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        double threshold = useHrm
                ? HrmConfig.TARGET_SWITCH_THRESHOLD.get()
                : HrmConfig.TARGET_SWITCH_MIN_DELTA.get();
        if (best != current && (bestScore - currentScore) >= threshold) {
            mob.setTarget(best);
        }
    }

    private static double threatScore(Mob mob, LivingEntity target, double dist, double range, LivingEntity lastHurt) {
        double attack = 0.0;
        if (target.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            attack = safeAttributeValue(target, Attributes.ATTACK_DAMAGE, 0.0);
        }
        double armor = target.getArmorValue();
        double hp = target.getHealth() / Math.max(1.0, target.getMaxHealth());
        double speed = 0.0;
        if (target.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            speed = safeAttributeValue(target, Attributes.MOVEMENT_SPEED, 0.0);
        }
        double playerBias = target instanceof Player ? HrmConfig.THREAT_PLAYER_BIAS.get() : 1.0;
        double look = 0.0;
        if (target.getLookAngle() != null) {
            look = Math.max(0.0, target.getLookAngle().normalize().dot(mob.position().subtract(target.position()).normalize()));
        }
        double score = (attack * HrmConfig.THREAT_WEIGHT_DAMAGE.get()
                + armor * HrmConfig.THREAT_WEIGHT_ARMOR.get()
                + hp * HrmConfig.THREAT_WEIGHT_HEALTH.get()
                + speed * HrmConfig.THREAT_WEIGHT_SPEED.get()
                + 1.0) * playerBias;
        score *= (1.0 + look * HrmConfig.THREAT_WEIGHT_LOOK.get());
        double distFactor = (range - dist) / Math.max(1.0, range);
        score *= (0.7 + distFactor * HrmConfig.THREAT_WEIGHT_DISTANCE.get());
        if (lastHurt != null && lastHurt == target) {
            score *= HrmConfig.THREAT_LAST_HURT_BONUS.get();
        }
        return score / Math.max(1.0, dist);
    }

    private static double safeAttributeValue(LivingEntity entity, Holder<Attribute> attribute, double fallback) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return fallback;
        }
        return instance.getValue();
    }
}
