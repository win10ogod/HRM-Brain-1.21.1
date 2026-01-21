# HRM Brain

HRM Brain is a NeoForge 1.21.1 **core AI mod**: each species shares a single HRM “brain” that learns from combat and gradually develops distinct behavior. The core focuses on learning and decision-making (no player-mechanic changes) and exposes a stable addon API for extending rewards, target scoring, and weapon evaluation.

## Modules
- `hrmbrain` (core mod): runtime brain, learning loop, config UI.
- `hrmbrain-api` (API jar): public hooks for addons.
- `hrmbrain-addon-example` (example addon): shows how to register hooks.

## Features
- **Per-species shared HRM** (kills/deaths shape the species brain)
- **Optional full HRM control** for target acquisition/switching (no scripted threat logic)
- **HRM-based targeting** with learned target scores
- **Weapon pickup + learning** from equipment upgrades
- **Addon API**: reward hooks, target scoring hooks, target filters, weapon score hooks

## Acknowledgements
This project is inspired by the *Hierarchical Reasoning Model (HRM)* paper (arXiv:2506.21734v3). Thank you to the authors for the research and open publication.

## Install (players)
1. Build or download the core mod jar.
2. Put `hrmbrain-*.jar` into your `mods/` folder.

> The core jar already bundles the API classes. Addon jars can target the API without requiring a separate API mod at runtime.

## Build
From the repo root:
```bash
./gradlew build
```
Artifacts:
- Core: `build/libs/hrmbrain-<version>.jar`
- API: `hrmbrain-api/build/libs/hrmbrain-api-<version>.jar`
- Example addon: `hrmbrain-addon-example/build/libs/hrmbrain_example-<version>.jar`

## Documentation
- `docs/INTRO.md` – overview and design notes
- `docs/API.md` – API reference + examples
- `docs/ADDON_EXAMPLE.md` – example addon walkthrough
- `docs/CONFIG.md` – key config options

## Contributing
Issues and PRs are welcome. Keep API changes backward compatible when possible.

## License
Set your preferred license before publishing. The repo currently uses `mod_license` from `gradle.properties`.
