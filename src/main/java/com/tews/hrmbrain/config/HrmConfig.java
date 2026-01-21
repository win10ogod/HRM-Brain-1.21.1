package com.tews.hrmbrain.config;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class HrmConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Master toggle for HRM brain behavior.")
            .define("enabled", true);

    public static final ModConfigSpec.BooleanValue HOSTILE_ONLY = BUILDER
            .comment("If true, only apply to hostile mobs (MobCategory.MONSTER).")
            .define("hostileOnly", false);

    public static final ModConfigSpec.BooleanValue ENABLE_THREAT_ASSESSMENT = BUILDER
            .comment("Enable enhanced threat assessment for smarter target choices and risk-aware behavior.")
            .define("enableThreatAssessment", true);

    public static final ModConfigSpec.BooleanValue ENABLE_PROACTIVE_COMBAT = BUILDER
            .comment("Enable proactive target acquisition (mobs will seek combat when idle).")
            .define("enableProactiveCombat", true);

    public static final ModConfigSpec.BooleanValue ENABLE_FULL_HRM_CONTROL = BUILDER
            .comment("Let HRM fully control target acquisition/switching without scripted logic.")
            .define("enableFullHrmControl", false);

    public static final ModConfigSpec.BooleanValue ENABLE_HRM_TARGETING = BUILDER
            .comment("Use HRM-learned target scoring for acquisition/switching (no scripted threat logic).")
            .define("enableHrmTargeting", true);

    public static final ModConfigSpec.BooleanValue ENABLE_HUMAN_LIKE_MOVEMENT = BUILDER
            .comment("Enable human-like movement behaviors (peeking, cautious strafing, timed reposition).")
            .define("enableHumanLikeMovement", false);

    public static final ModConfigSpec.BooleanValue ENABLE_ATTRIBUTE_SCALING = BUILDER
            .comment("Enable HRM attribute modifiers (speed/damage/health/armor/etc).")
            .define("enableAttributeScaling", false);

    public static final ModConfigSpec.BooleanValue ENABLE_WEAPON_PICKUP = BUILDER
            .comment("Allow mobs to seek and pick up dropped weapons when idle.")
            .define("enableWeaponPickup", true);

    public static final ModConfigSpec.BooleanValue ENABLE_TARGET_SWITCHING = BUILDER
            .comment("Allow AI to reconsider and switch targets based on threat scoring.")
            .define("enableTargetSwitching", true);

    public static final ModConfigSpec.DoubleValue PROACTIVE_RANGE_MULTIPLIER = BUILDER
            .comment("Multiplier applied to follow range when scanning for proactive targets.")
            .defineInRange("proactiveRangeMultiplier", 1.2, 0.5, 4.0);

    public static final ModConfigSpec.DoubleValue RETREAT_SPEED_MULTIPLIER = BUILDER
            .comment("Speed multiplier applied when retreating.")
            .defineInRange("retreatSpeedMultiplier", 1.1, 0.3, 1.5);

    public static final ModConfigSpec.DoubleValue TARGET_LEARNING_RATE = BUILDER
            .comment("Learning rate for HRM target scoring head.")
            .defineInRange("targetLearningRate", 0.05, 0.0, 0.5);

    public static final ModConfigSpec.DoubleValue TARGET_SWITCH_THRESHOLD = BUILDER
            .comment("Minimum HRM score margin to switch targets.")
            .defineInRange("targetSwitchThreshold", 0.0, 0.0, 2.0);

    public static final ModConfigSpec.DoubleValue WEAPON_PICKUP_RANGE = BUILDER
            .comment("Search radius for dropped weapons.")
            .defineInRange("weaponPickupRange", 8.0, 2.0, 24.0);

    public static final ModConfigSpec.DoubleValue WEAPON_PICKUP_SPEED = BUILDER
            .comment("Move speed when seeking a weapon.")
            .defineInRange("weaponPickupSpeed", 1.05, 0.6, 1.6);

    public static final ModConfigSpec.IntValue WEAPON_SEARCH_INTERVAL = BUILDER
            .comment("Ticks between weapon search scans (20 ticks = 1s).")
            .defineInRange("weaponSearchInterval", 40, 10, 200);

    public static final ModConfigSpec.DoubleValue WEAPON_UPGRADE_REWARD = BUILDER
            .comment("Reward when equipping a stronger weapon.")
            .defineInRange("weaponUpgradeReward", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue TARGET_SWITCH_INTERVAL = BUILDER
            .comment("Ticks between target reconsideration (20 ticks = 1s).")
            .defineInRange("targetSwitchInterval", 80, 20, 600);

    public static final ModConfigSpec.DoubleValue TARGET_SWITCH_MIN_DELTA = BUILDER
            .comment("Minimum threat score delta required to switch targets.")
            .defineInRange("targetSwitchMinDelta", 0.25, 0.0, 5.0);

    public static final ModConfigSpec.IntValue HUMAN_STRAFE_HOLD_TICKS = BUILDER
            .comment("How long to keep a strafe direction before flipping.")
            .defineInRange("humanStrafeHoldTicks", 45, 10, 200);

    public static final ModConfigSpec.IntValue HUMAN_PEEK_COOLDOWN = BUILDER
            .comment("Cooldown (ticks) between peek/reposition moves.")
            .defineInRange("humanPeekCooldown", 45, 10, 200);

    public static final ModConfigSpec.IntValue HUMAN_BURST_INTERVAL = BUILDER
            .comment("Interval (ticks) between forward burst windows.")
            .defineInRange("humanBurstInterval", 60, 20, 200);

    public static final ModConfigSpec.IntValue HUMAN_BURST_DURATION = BUILDER
            .comment("Duration (ticks) of forward burst.")
            .defineInRange("humanBurstDuration", 14, 4, 60);

    public static final ModConfigSpec.DoubleValue HUMAN_LOOK_STRAFE_BOOST = BUILDER
            .comment("Strafe multiplier when target is looking at the mob.")
            .defineInRange("humanLookStrafeBoost", 1.35, 0.5, 3.0);

    public static final ModConfigSpec.DoubleValue HUMAN_LOOK_FORWARD_PENALTY = BUILDER
            .comment("Forward movement penalty when target is looking at the mob.")
            .defineInRange("humanLookForwardPenalty", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue HUMAN_FLANK_DISTANCE = BUILDER
            .comment("Base flank distance multiplier for repositioning.")
            .defineInRange("humanFlankDistance", 0.6, 0.1, 2.0);

    public static final ModConfigSpec.DoubleValue HUMAN_BACKSTEP_DISTANCE = BUILDER
            .comment("Backstep distance multiplier when cautious.")
            .defineInRange("humanBackstepDistance", 0.5, 0.1, 2.0);

    public static final ModConfigSpec.DoubleValue PERSONALITY_STRENGTH = BUILDER
            .comment("Magnitude of per-mob personality offsets.")
            .defineInRange("personalityStrength", 0.22, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue INDIVIDUAL_LEARNING_RATE = BUILDER
            .comment("Learning rate for per-mob behavior bias.")
            .defineInRange("individualLearningRate", 0.04, 0.0, 0.5);

    public static final ModConfigSpec.DoubleValue ACTION_NOISE = BUILDER
            .comment("Small randomness applied to movement decisions.")
            .defineInRange("actionNoise", 0.08, 0.0, 0.5);

    public static final ModConfigSpec.DoubleValue LOW_STATE_RESET_FACTOR = BUILDER
            .comment("Decay applied to low-level state after each high-level update.")
            .defineInRange("lowStateResetFactor", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue THREAT_WEIGHT_DAMAGE = BUILDER
            .comment("Threat scoring weight: target attack damage.")
            .defineInRange("threatWeightDamage", 1.2, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue THREAT_WEIGHT_ARMOR = BUILDER
            .comment("Threat scoring weight: target armor.")
            .defineInRange("threatWeightArmor", 0.8, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue THREAT_WEIGHT_HEALTH = BUILDER
            .comment("Threat scoring weight: target health ratio.")
            .defineInRange("threatWeightHealth", 4.0, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue THREAT_WEIGHT_SPEED = BUILDER
            .comment("Threat scoring weight: target movement speed.")
            .defineInRange("threatWeightSpeed", 1.0, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue THREAT_WEIGHT_DISTANCE = BUILDER
            .comment("Threat scoring weight: distance preference.")
            .defineInRange("threatWeightDistance", 1.0, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue THREAT_WEIGHT_LOOK = BUILDER
            .comment("Threat scoring weight: target looking at mob.")
            .defineInRange("threatWeightLook", 0.35, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue THREAT_PLAYER_BIAS = BUILDER
            .comment("Threat multiplier for players.")
            .defineInRange("threatPlayerBias", 1.35, 0.5, 5.0);

    public static final ModConfigSpec.DoubleValue THREAT_LAST_HURT_BONUS = BUILDER
            .comment("Threat multiplier if target recently hurt the mob.")
            .defineInRange("threatLastHurtBonus", 1.5, 1.0, 5.0);

    public static final ModConfigSpec.IntValue HIGH_LEVEL_PERIOD = BUILDER
            .comment("Ticks between high-level (species) updates.")
            .defineInRange("highLevelPeriod", 10, 1, 200);

    public static final ModConfigSpec.IntValue LOW_LEVEL_STEPS = BUILDER
            .comment("Low-level update steps per tick while in combat.")
            .defineInRange("lowLevelSteps", 3, 1, 20);

    public static final ModConfigSpec.DoubleValue MAX_SPEED_BONUS = BUILDER
            .comment("Maximum movement speed bonus (as a multiplier). 0.5 = +50%.")
            .defineInRange("maxSpeedBonus", 1.0, 0.0, 3.0);

    public static final ModConfigSpec.DoubleValue MAX_DAMAGE_BONUS = BUILDER
            .comment("Maximum attack damage bonus (as a multiplier). 0.5 = +50%.")
            .defineInRange("maxDamageBonus", 1.5, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue MAX_HEALTH_BONUS = BUILDER
            .comment("Maximum max-health bonus (as a multiplier). 0.5 = +50%.")
            .defineInRange("maxHealthBonus", 1.0, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue MAX_ARMOR_BONUS = BUILDER
            .comment("Maximum armor bonus (as a multiplier). 0.5 = +50%.")
            .defineInRange("maxArmorBonus", 1.0, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue MAX_ATTACK_SPEED_BONUS = BUILDER
            .comment("Maximum attack speed bonus (as a multiplier). 0.5 = +50%.")
            .defineInRange("maxAttackSpeedBonus", 0.8, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue MAX_FOLLOW_RANGE_BONUS = BUILDER
            .comment("Maximum follow range bonus (as a multiplier). 0.5 = +50%.")
            .defineInRange("maxFollowRangeBonus", 0.8, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue MAX_KNOCKBACK_RESIST_BONUS = BUILDER
            .comment("Maximum knockback resistance bonus (0.5 = +50%).")
            .defineInRange("maxKnockbackResistBonus", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue LEVELING_THRESHOLD = BUILDER
            .comment("Deaths + kills required for a species to reach full strength.")
            .defineInRange("levelingThreshold", 10, 1, 10000);

    public static final ModConfigSpec.DoubleValue LEARNING_RATE = BUILDER
            .comment("RL policy update rate for the species brain.")
            .defineInRange("learningRate", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue VALUE_RATE = BUILDER
            .comment("Baseline/value update rate for the species brain.")
            .defineInRange("valueRate", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue REWARD_SCALE = BUILDER
            .comment("Global scale for per-tick rewards.")
            .defineInRange("rewardScale", 1.8, 0.0, 5.0);

    public static final ModConfigSpec.BooleanValue LOG_REWARD = BUILDER
            .comment("Log average reward per species to server console.")
            .define("logReward", false);

    public static final ModConfigSpec.IntValue LOG_REWARD_INTERVAL = BUILDER
            .comment("Ticks between reward log lines (20 ticks = 1s).")
            .defineInRange("logRewardInterval", 200, 20, 6000);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> ENTITY_DENYLIST = BUILDER
            .comment("Entity IDs to exclude, e.g. minecraft:creeper. Use this to opt out specific passive mobs.")
            .defineListAllowEmpty("entityDenylist", List.of("minecraft:creeper", "minecraft:enderman"), () -> "", HrmConfig::isValidEntityId);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private static boolean isValidEntityId(Object obj) {
        if (!(obj instanceof String value)) {
            return false;
        }
        return ResourceLocation.tryParse(value) != null;
    }

    private HrmConfig() {}
}
