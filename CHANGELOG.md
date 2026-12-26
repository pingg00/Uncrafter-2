# Changelog

## 1.7.0 - Minecraft 1.21.11

- Port of 1.7.0 to Minecraft 1.21.11 for NeoForge and Fabric. JEI integration is not available yet.

## 1.7.0 - Minecraft 1.21.1

- Recipe panel: items with several recipes or interchangeable materials let the player choose what to get back.
- Storage blocks and recolor recipes are no longer reversed (no 9 ingots into a block, no bed into another bed).
- Stronger duplication check that covers every ingredient a player can take.
- New config option `allowMaterialChoice`.
- Basic Uncrafter recipe uses copper blocks instead of obsidian, with a copper-colored top.
- The Take button is gone; ingredients are taken by clicking them.
- Project split into `common`, `neoforge`, `fabric` and `forge` modules.
