# RPG Attribute System — Patch Notes

Release notes for each version, newest first. The publish workflow uploads `patchnotes/<version>.md` as each store file's changelog.

- [5.1.4](5.1.4.md)
- [5.1.3](5.1.3.md)
- [5.1.2](5.1.2.md)
- [5.1.1](5.1.1.md)
- [5.1.0](5.1.0.md)
- [5.0.1](5.0.1.md)
- [5.0.0](5.0.0.md)
- [4.3.0](4.3.0.md)
- [4.2.6](4.2.6.md)
- [4.2.5](4.2.5.md)
- [4.2.4](4.2.4.md)
- [4.2.3](4.2.3.md)
- [4.2.2](4.2.2.md)

The combined history below predates the per-version files.

## 4.3.0 (development)

- Optional cached server-side entity/tag VP rules, base overrides and difficulty/effective-armor weighting; generated defaults remain disabled.
- Admin `/ras reload mob_xp` with last-good reload protection and validation diagnostics.
- Readable native-pixel stats/allocation/combat UI with larger labeled controls, responsive paging, complete tooltips and configurable totals.
- Precise current/next-value tooltips reveal small upgrades while rows keep compact values.
- Fresh attribute3 summary label corrected to Attack Speed; imported configuration stays intact.
- Configuration studio development export, shared runtime/preview fixtures, and a five-workspace loader CI matrix.
- Reject nonfinite XP input and overflowing awards/player totals.

No release publication yet. See [verification notes](docs/verification/4.3.0.md) for exact tested and pending stages.

## 4.2.6

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge) · Minecraft 26.3 (Fabric, NeoForge)

### Platforms

- **Minecraft 26.3** — new isolated MultiLoader workspace (`26.3/`) for Fabric and NeoForge. Gameplay, attributes, configs, and commands match the 26.2 4.2.6 line.

### Bug fixes

- **HUD respects Hide GUI (F1)** — the RAS level/VP overlay now hides with the vanilla HUD when Hide GUI is on.

### Upgrade

Replace the loader jar for your Minecraft version with **4.2.6**. Server and clients should run the same RAS version.

---

## 4.2.5

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **Admin command OP gate** — `/ras add attributes`, `xp`, `set xp`, `reset`, `unlock`, and `lock` now require OP level 4 (same as `/ras add level`).
- **Admin-on-other-player** — `/ras add attributes … <player>` and `/ras reset <player>` no longer re-run the command as the target.
- **Attribute IDs 11–15** — lock/unlock/add-attributes accept 1–15; add-points no longer remaps 11+ onto attribute 10.
- **Icons 11+** — missing `icon_path` reuses `att_1`–`att_10` instead of a broken `att_11.png`.

### Docs

Operator restrictions, NeoForge vs Forge jar selection, HUD/GUI text shadow (`gui_shadow_color`), and attribute 11+ lock/icon behaviour. See `docs/listing-notes.md` for CurseForge/Modrinth reply text.

### Upgrade

Replace the loader jar for your Minecraft version with **4.2.5**. Server and clients should run the same RAS version.

---

## 4.2.4

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **`/ras add level` permission** — requires OP level 4 as documented (security fix).
- **Stats-display sync protocol** — version-tolerant `gui_shadow_color` wire format; fixes join failures when clients and servers are not on the exact same jar (4.2.3 regression).

### Upgrade

Replace the loader jar for your Minecraft version with **4.2.4**. Mixed 4.2.2 clients on a 4.2.4 server are supported again.

## 4.2.3

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### New features

- **`/ras level [player]`** — show RPG level (self by default; other players require OP or `rpg_attribute_system.level.other`).
- **`/ras rewards [level]`** — list deterministic level-up rewards from `levelup_rewards.json`.

### Configuration

- **`gui_shadow_color`** in `stats_display.json` — configurable cream underlay for book-style GUI text (default `#80F3E1B5`); synced on join.

### Upgrade

Replace the loader jar for your Minecraft version with **4.2.3**. Clients on 4.2.2 can join 4.2.3 servers, but **4.2.3 clients on older servers may fail to join** — prefer **4.2.4** for mixed-version networks.

## 4.2.1

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **NeoForge 26.1.2 startup crash (BlockEvent.BreakEvent missing)** — NeoForge block-break handler now uses `BreakBlockEvent` on 26.1.2 so the mod loads correctly.

### Upgrade

Replace the loader jar for your Minecraft version with **4.2.1**. Existing configuration files remain intact.

## 4.2.0

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.1.2 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Configuration

- Fresh installations now generate only the first eight built-in attribute files (`attribute_1.json` through `attribute_8.json`).
- Additional attributes must be created manually and can use the existing configurable display and command settings.
- The default maximum level for generated attributes is now **500**.
- Existing attribute files are preserved during upgrades; this change does not delete or rewrite custom attributes 9–15.

### Upgrade

Replace the loader jar for your Minecraft version with **4.2.0**. Existing configuration files remain intact; the new eight-attribute default applies to files created after the upgrade.

---

## 4.1.4

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **26.2 blank menu / HUD text** — text colors updated to opaque ARGB for MC 26.2 `GuiGraphics` rendering (Attributes menu, Combat Stats tab, level overlay).
- **Combat Stats all zeros** — vanilla attributes resolved via `Attributes.*` holders so Health, Damage, Armor, etc. show real values on all loaders.

### Upgrade

Replace all RAS jars with **4.1.4** (remove any `*(1).jar` duplicates). Restart fully.

See also: `RPG-Attribute-System-4.1.4-PatchNotes.md`.

---

## 4.1.3

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **Fabric 26.2 launch crash** — removed duplicate `PayloadTypeRegistry` registration of `sync_items_lock` that threw `Packet type … is already registered!` during Fabric `main` entrypoint.

### Upgrade

Replace all RAS jars with **4.1.3** (remove any `*(1).jar` duplicates). Restart fully. Other MC lines are version-synced only.

See also: `RPG-Attribute-System-4.1.3-PatchNotes.md`.

---

## 4.1.2

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **`cmd_to_exc` no longer appended on update (#36)** — scaffolding only sets missing keys; existing command arrays (even empty) are preserved.
- **`[param(X)]` scaling in tooltips/cache (#37, #39)** — `baseIncrement` resolved from commands so next-value previews match real per-point growth.
- **Attributes 9–15 scaffolding + 1.20.1 sync (#38)** — missing attribute/display files created safely; 1.20.1 clients receive synced display names and tips.

### Upgrade

Update server and clients together. Trim any duplicate `cmd_to_exc` lines if a prior build appended defaults.

See also: `RPG-Attribute-System-4.1.2-PatchNotes.md`, `docs/changelog.md`.

---

## 4.1.1

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### Bug fixes

- **Item-lock tooltips for modded / server-only entries** — syncs `items_lock` (`enabled`, `show_tooltip`, `items_list`) from server to client on join so WeaponExpanded and other modded locks show requirement tooltips.
- **`show_tooltip` honored on 1.21.1 / 26.2** — previously ignored on those lines.

### Upgrade

No config migration. Update server and clients together; re-join after editing server `items_lock.json`.

See also: `RPG-Attribute-System-4.1.1-PatchNotes.md`, `docs/changelog.md`.

---

## 4.1.0

**Supported platforms:** Minecraft 1.20.1 (Fabric, Forge) · Minecraft 1.21.1 (Fabric, NeoForge) · Minecraft 26.2 (Fabric, NeoForge)

### New features

- **Public read API** — other mods can now query player progression and combat stats without duplicating RAS formulas.
- **`CombatSnapshot` record** — immutable snapshot of final MC attribute values after RAS, gear, and effects.
- **`RasApi.isAvailable()`** — check that RAS is loaded.
- **`RasApi.getLevel(Player)`** — returns the player's current RPG level (server-side).
- **`RasApi.getCombatSnapshot(Player)`** — returns final `maxHealth`, `attackDamage`, `armor`, `armorToughness`, `movementSpeed`, and `rpgLevel`.
- **Updated API documentation** — `docs/API.md` expanded to cover read and write endpoints.

### API reference

Package: `tn.nightbeam.ras.api`

| Method | Description |
|--------|-------------|
| `isAvailable()` | Returns `true` when RAS classes are on the classpath |
| `getLevel(Player)` | Player RPG level after migration (server-side) |
| `getCombatSnapshot(Player)` | Final combat attribute values from MC attribute instances |
| `respec(Player)` / `respec(Player, RespecOptions)` | Reset allocated points (unchanged) |
| `applyTemplate(Player, String)` | Apply a build template (unchanged) |

`CombatSnapshot` fields:

| Field | Source |
|-------|--------|
| `rpgLevel` | `rpg_attribute_system:rpg_level` synced attribute |
| `maxHealth` | `Attributes.MAX_HEALTH` final value |
| `attackDamage` | `Attributes.ATTACK_DAMAGE` final value |
| `armor` | `Attributes.ARMOR` final value |
| `armorToughness` | `Attributes.ARMOR_TOUGHNESS` final value |
| `movementSpeed` | `Attributes.MOVEMENT_SPEED` final value |

### Integration notes

- All read/write API calls except `isAvailable()` must run **server-side** on `ServerPlayer`.
- Other mods should call `getCombatSnapshot()` for balancing — do **not** reimplement RAS scaling math.
- **RPG Mob Leveling System 2.0+** consumes this API via reflection for player-based mob scaling and combat rebalance.

### Example

```java
import tn.nightbeam.ras.api.RasApi;
import tn.nightbeam.ras.api.CombatSnapshot;

if (RasApi.isAvailable()) {
    int level = RasApi.getLevel(player);
    CombatSnapshot snap = RasApi.getCombatSnapshot(player);
    // snap.maxHealth(), snap.attackDamage(), etc.
}
```

### Breaking changes

None. This is an additive release — all existing respec and template API behavior is unchanged.

---

## 4.0.0

- MultiLoader support across 1.20.1, 1.21.1, and 26.2.
- Player XP curve, attribute point allocation, and configurable stat scaling.
- Respec system with Scroll of Rebirth and admin commands.
- Build templates for quick stat distribution.
- Public write API: `RasApi.respec()`, `RasApi.applyTemplate()`.
- Synced `rpg_attribute_system:rpg_level` Minecraft attribute.
