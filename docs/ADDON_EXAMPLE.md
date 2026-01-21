# Example Addon

`hrmbrain-addon-example` demonstrates how to extend the core mod with hooks.

What it does:
- Slightly prefers player targets
- Rewards mobs for holding a weapon
- Prefers swords when picking up weapons

Build:
```bash
./gradlew :hrmbrain-addon-example:build
```

Output jar:
`hrmbrain-addon-example/build/libs/hrmbrain_example-<version>.jar`

Install:
1. Put the **core** jar and the **example addon** jar into `mods/`.
2. Start the game and verify the addon loads.
