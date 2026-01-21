# HRM Brain – Overview

HRM Brain is a learning core for Minecraft mobs. Each species shares a single HRM state that evolves through combat and survival signals. The goal is to replace brittle scripted logic with a trainable, extensible behavior system.

Design principles:
- **Shared species brain**: each `EntityType` has its own HRM state.
- **Mod-friendly**: API hooks allow addon mods to extend scoring and rewards.
- **No player mechanic changes**: the core only affects mob AI.

The core mod is meant to be a platform. Addons can specialize behavior without forking or patching the core.
