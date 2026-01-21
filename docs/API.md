# HRM Brain API

The API is provided by `hrmbrain-api` and bundled inside the core mod jar at runtime.

## Entry Point
```java
HrmApi api = HrmApi.get();
```

## Hooks
### Reward Hook
Add or subtract reward each tick.
```java
api.registerRewardHook(ctx -> {
    if (ctx.mob().getMainHandItem().isEmpty()) return -0.02f;
    return 0.01f;
});
```

### Target Score Hook
Adjust HRM target scoring.
```java
api.registerTargetScoreHook(ctx -> ctx.candidate() instanceof Player ? 0.15f : 0.0f);
```

### Target Filter
Allow or reject candidates entirely.
```java
api.registerTargetFilter(ctx -> !(ctx.candidate() instanceof Villager));
```

### Weapon Score Hook
Bias weapon evaluation (used for pickup and upgrades).
```java
api.registerWeaponScoreHook(ctx -> ctx.stack().getItem() instanceof SwordItem ? 1.5f : 0.0f);
```

## Species Info
```java
api.getSpeciesInfo(level, new ResourceLocation("minecraft:zombie"))
   .ifPresent(info -> { /* read-only data */ });
```

## Notes
- Hooks are additive; they **do not** replace the core logic.
- Keep hooks fast; they run frequently.
