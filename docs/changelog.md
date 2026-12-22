# Changelog

## Unreleased

- The soulslike HUD shows your health as numbers, for example `186 / 200`, with absorption in gold after it (`+8`). On by default; turn it off with `hud_show_health_text: false` in `config/ras/display/ui.json`, and reword it with `hud.health` and `hud.health_absorption` in `texts.json`. Client-side only.
- New `level_requirements_enabled` in `config/ras/settings.json` (on by default): set it to `false` and no tool, weapon, armor or block needs a level, whatever `items_lock.json` and `blocks_lock.json` say.
- Up to 100 attributes instead of 15: `/ras add attributes`, `/ras lock` and `/ras unlock` accept IDs 1–100. Existing attributes, spent points and saves are unchanged.
- `/ras lock` and `/ras unlock` no longer create an empty attribute when `attribute_<id>.json` doesn't exist. They say which file is missing.
- Fixed: settings added by an update never showed up in an existing `config/ras/settings.json`, so `vanilla_xp_conversion` and `show_level_on_nameplate` from 5.2.0 were missing for everyone who updated. The first start now adds them once with their defaults. Your values stay as they are, and a setting you delete afterwards stays deleted.
- Fixed: the fallback label for attribute 3's total said "Total Mana Bonus" instead of "Total Attack Speed Bonus".

## 5.2.0

- New `vanilla_xp_conversion` in `config/ras/settings.json` (off by default): vanilla XP orbs players pick up (ores, breeding, Bottles o' Enchanting, smelting, fishing, trading) also give RPG XP, at `vanilla_xp_conversion_rate` (default `1.0`). Orbs from mob deaths are left out unless `vanilla_xp_conversion_from_mob_kills` is `true`, since kills already give RPG XP. Players keep their vanilla XP.
- A stat can raise several attributes with one `base set` command each. Only the first starts at `init_val_attribute`; the others start at their attribute's default and add their own `[param(X)]` per point. Before, every extra attribute also started at `init_val_attribute`. The Level Up screen previews each attribute with its own rate, and the config check no longer warns about the extra commands' `[param(X)]`.
- Players' levels show under their names and in the player list (Tab) in multiplayer, through a vanilla scoreboard objective named `ras_level`. It only takes those spots if no other scoreboard is shown there. Turn it off with `show_level_on_nameplate: false` in `config/ras/settings.json`. Server-side only.

## 5.1.0

- Level-up banner title centered between its gold lines; it used to sit high and touch the upper line. Menu header titles and row, button and tab text are centered by their actual glyphs.
- New `config/ras/display/texts.json`: every menu, HUD and banner text can be reworded or translated, with placeholders, `§` color codes, and empty texts to hide optional parts.
- New `ui.json` options: accent, text, increase and decrease colors; banner position, duration, background, detail line and volume; HUD width, background, level and experience lines, idle fade; menu background opacity, sound volume and tooltip delay.
- `ui.json` and `texts.json` apply while the game runs. Invalid values fall back to their defaults and numbers are clamped.
- Client-side only: 5.0.x and 5.1.0 clients and servers can join each other.

See the [release notes](../patchnotes/5.1.0.md), [Client Configuration](configuration/client.md#menu-and-hud-presentation-uijson) and [verification record](verification/5.1.0.md).

## 5.0.1

- Attribute bonuses from `base set` commands are applied as RAS-owned attribute modifiers instead of overwriting the base value, so other mods, scripts and datapacks that write base values (common for attack damage, armor and armor toughness in large packs) no longer erase them. Values are unchanged in an unmodded game, and existing characters are converted once on login without double counting.
- Config files are never rebuilt from defaults because RAS could not read them. ANSI and UTF-8 BOM files and trailing commas are read; a file that still cannot be read is left untouched and reported with its line and column.
- Attribute files 1–8 follow `strict_config_mode`; `init_val_starting_level` and an empty `totals` list are kept; `/ras lock`/`unlock` no longer write back a stale copy; saves go through a temporary file.

See the [release notes](../patchnotes/5.0.1.md) and [verification record](verification/5.0.1.md).

## 5.0.0 — The Ascendant Update

- Soulslike Level Up screen: stage points with live `current → after` previews for every attribute, measured stat and configured total, then confirm once. Status and Records pages, keyboard-first controls, and a responsive one- to three-column layout.
- Atomic `allocate_attributes` request: the server validates every attribute and the total cost before spending anything, then applies points with the existing per-point rules.
- Server-measured `stat_preview` stream: displayed stats include equipment, effects and other mods' modifiers, and previews use the real modifier formula. Non-synced stats such as attack damage are now correct.
- Bundled OFL serif fonts rasterized per GUI scale, eased animations, ambient motes, a cinematic level-up banner, and a matching soulslike HUD (the classic HUD remains available).
- New client settings in `config/ras/display/ui.json`; see [Client Configuration](configuration/client.md#menu-and-hud-presentation-uijson).
- NeoForge HUD overlay is drawn once per frame as a registered GUI layer.
- Clients and servers must both run 5.0.0. Configuration, player data and the API are unchanged.

See the [release notes](../patchnotes/5.0.0.md) and the [Level Up screen guide](guides/level-up-screen.md).

## 4.3.0

- Optional cached server-side entity/tag VP rules, base overrides and difficulty/effective-armor weighting; generated defaults remain disabled.
- Admin `/ras reload mob_xp` with last-good reload protection and validation diagnostics.
- Readable native-pixel stats/allocation/combat UI with larger labeled controls, responsive paging, complete tooltips and configurable totals.
- Precise current/next-value tooltips reveal small upgrades while rows keep compact values.
- Fresh attribute 3 summary label corrected to Attack Speed; imported configuration stays intact.
- Standalone local-only configuration-studio export for the 4.3.0 contract, actual Java/export/preview parity checks, and a five-workspace loader CI matrix.
- Reject nonfinite XP input and overflowing awards/player totals.

See the [release notes](../patchnotes/4.3.0.md) and [commit-bound verification record](verification/4.3.0.md) for compatibility, exact evidence, and runtime/visual coverage limits.

## 4.2.6

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge) · Minecraft 26.3 (Fabric, NeoForge)

### Bug Fixes

- **HUD respects Hide GUI (F1)** — `LevelOverlayRenderer` returns early when `options.hideGui` is set, so the RAS level/VP overlay no longer stays visible after F1.

---

## 4.2.5

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug Fixes

- **Admin `/ras` commands** — `/ras add attributes`, `/ras xp`, `/ras set xp`, `/ras reset`, `/ras unlock`, and `/ras lock` now require OP level 4, matching the existing docs and the 4.2.4 `/ras add level` gate. Non-ops no longer tab-complete those subcommands.
- **Admin-on-other-player** — `/ras add attributes … <player>` and `/ras reset <player>` no longer re-run the command as the target (which would fail once the OP gate exists).
- **Attribute IDs 11–15** — `/ras add attributes`, `/ras unlock`, and `/ras lock` accept 1–15. Adding points to ID 11+ no longer remaps onto attribute 10.
- **Missing icons for IDs 11+** — empty `icon_path` reuses bundled `att_1.png`–`att_10.png` instead of requesting a non-existent `att_11.png`.

### Documentation

- How to restrict commands to ops (OP 4; no extra config; Fabric LuckPerms only for respec/template).
- Which CurseForge/Modrinth jar to download (NeoForge vs Forge; jauml required on every loader; not Paper/Folia).
- Attribute 11+ lock/icon behaviour and `gui_shadow_color` (no text-shadow boolean).
- Paste-ready store replies: [listing-notes.md](listing-notes.md).

---

## 4.2.4

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug Fixes

- **`/ras add level` permission** — enforce OP level 4 on the admin level-grant command.
- **Stats-display sync protocol** — backward-compatible `gui_shadow_color` encoding; fixes mixed-version join failures introduced in 4.2.3.

---

## 4.2.3

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### New Features

- **`/ras level [player]`** — display RPG level; other players require OP or `rpg_attribute_system.level.other`.
- **`/ras rewards [level]`** — list deterministic level-up rewards from `levelup_rewards.json`.

### Configuration

- **`gui_shadow_color`** in `stats_display.json` — configurable GUI text underlay colour (default `#80F3E1B5`); server sync on join.

---

## 4.2.1

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug Fixes

- **NeoForge 26.1.2 startup crash** — update block-break event handler to use `BreakBlockEvent` on 26.1.2 (fixes missing `BlockEvent.BreakEvent`).

---

## 4.2.0

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Configuration

- Fresh installations generate only `attribute_1.json` through `attribute_8.json` by default.
- Attributes 9–15 are now opt-in and must be created manually.
- Generated attributes use a default maximum level of **500**.
- Existing configuration files, including manually created custom attributes, are preserved during upgrades.

---

## 4.1.2

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug Fixes

- **`cmd_to_exc` append on update (#36)** — attribute scaffolding only sets missing keys; existing command arrays are never merged with defaults.
- **`[param(X)]` in tooltips/cache (#37, #39)** — `baseIncrement` resolved from `cmd_to_exc` so next-value previews match real scaling.
- **Attributes 9–15 + 1.20.1 sync (#38)** — safe scaffolding for custom attribute slots; 1.20.1 clients receive synced display names and tips.

### Notes

- Update server and clients together on **4.1.2**. Remove duplicate `cmd_to_exc` lines if an older build appended defaults.

---

## 4.1.1

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug Fixes

- **Item-lock tooltips for modded / server-only entries** — `items_lock` (`enabled`, `show_tooltip`, `items_list`) is synced from server to client on join. Weapons added only in the server config (e.g. WeaponExpanded) now show requirement tooltips while remaining locked correctly.
- **`show_tooltip` honored on 1.21.1 / 26.2** — previously ignored on those lines; now respected after sync.

### Notes

- No config migration. Server and clients should both run **4.1.1**. Re-join after editing server `items_lock.json` to refresh tooltips.

---

## 4.1.0

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### New Features

- **Public read API** — other mods can now query player progression and combat stats without duplicating RAS formulas
- **`CombatSnapshot` record** — immutable snapshot of final Minecraft attribute values after RAS, gear, and effects
- **`RasApi.isAvailable()`** — check that RAS is loaded on the classpath
- **`RasApi.getLevel(Player)`** — returns the player's current RPG level (server-side)
- **`RasApi.getCombatSnapshot(Player)`** — returns final `maxHealth`, `attackDamage`, `armor`, `armorToughness`, `movementSpeed`, and `rpgLevel`

### Integration

- **RPG Mob Leveling System 2.0+** consumes the RAS API via reflection for player-based mob scaling and combat rebalance

### Breaking Changes

None. Additive release — all existing respec and template API behavior is unchanged.

---

## 4.0.0

### New Features

- MultiLoader support across 1.20.1, 1.21.1, and 26.2
- Player XP curve with configurable level cap and scale intervals
- Attribute point allocation into custom combat stats
- Configurable stat scaling via `cmd_to_exc` with `[param(X)]` placeholders
- Respec system with Scroll of Rebirth and admin commands
- Build templates for quick stat distribution
- Public write API: `RasApi.respec()`, `RasApi.applyTemplate()`
- Synced `rpg_attribute_system:rpg_level` Minecraft attribute
- HUD overlay with configurable positioning
- Item and block locking systems
- Level-up rewards (deterministic + random)
- Shared XP for multiplayer progression
- Config validation (warn/strict/fail modes)

---

## 3.4.0

- Respec system added (`/ras respec`, `Scroll of Rebirth`)
- Template system added (`/ras template apply`, `templates.json`)
- Config validation at startup (`ConfigValidator`, `validation_mode`)
- Synced `AttributeManager` cache for client lock/icon display
- Legacy NBT key preservation across config changes
- Multiplayer sync improvements on respawn, dimension change, and clone

---

## 3.2.0

- Fixed stat defaults after respawn (improved sync)
- Attribute metadata sync on player join
- Respawn and dimension change attribute reapplication

---

## See Also

- [Migration](migration.md) — Version upgrade instructions
- [Compatibility](compatibility.md) — Version matrix and platform support
