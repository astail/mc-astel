# Astel

[日本語](README.md) | **English**

A Paper plugin that answers, in‑game with a single `/astel`, the question **"which plugins are on this server right now, and what are their commands?"**
It's a **signboard** for your plugins — a cure for "I installed it but forgot the command" and "I can't remember what I even added."

```text
── Astel — astail plugins ─────────────
3 astail plugins (click a name for details):
● VillagerScope v1.2.0
    Commands: /villagerscope
● AchievementCheck v1.1.0
    Commands: /achievementcheck
● DuraAlert v1.0.1
    Commands: /duraalert

Details ▶ /astel <plugin>
Include third‑party plugins ▶ /astel all
```

- Everything shown is read **live from each plugin's own `plugin.yml`** at runtime. There is nothing to register by hand — drop the jar in and it appears automatically.
- **Yellow commands are clickable**: clicking pops the command into your chat box. **Hover** to see the description, aliases, and required permission.
- Clicking a `● plugin name` opens that plugin's command details (usage / description / aliases / permission).

---

## Why

As your own plugins pile up, it gets hard to remember what a given server actually has installed and what each command was. Opening every README is tedious, and reading about a plugin that isn't even on the server is pointless.

Astel enumerates the plugins **actually loaded on the server** via the Bukkit API and renders the command definitions declared in each `plugin.yml` (usage / description / aliases / permission) into in‑game chat. Nothing is hard‑coded, so as jars come and go from `plugins/`, the list always reflects what is really there right now.

---

## Requirements

| Item | Version |
| --- | --- |
| Server | Paper **26.2** (experimental channel) |
| Java | **25** (verified on 25.0.x) |
| Build | JDK 25 + Maven (`brew install openjdk@25 maven`) |
| Plugin dependencies | **None** |
| Client | **Vanilla is fine** (no mods) |

> This single jar is all you need. `paper-api` is `provided` (supplied by the server at runtime).
> The plugins it describes are **not** dependencies of Astel — if one is present it shows up, if not it doesn't.

---

## Usage

Drop the jar into `plugins/`, restart, and run one of:

| Command | Description |
| --- | --- |
| `/astel` | List **astail** plugins (main class under `io.github.astail`) |
| `/astel all` | List **every** plugin loaded on the server |
| `/astel <plugin>` | Show that plugin's command details (usage / description / aliases / permission) |
| `/astel help` | Show help for `/astel` itself |

`<plugin>` accepts the display name (e.g. `VillagerScope`) as well as a **command name or alias** (e.g. `villagerscope` / `ac`). Tab completion is supported.

### Example of `/astel <plugin>`

```text
── VillagerScope v1.2.0 ─────────────
Shows a villager's trades (cost ⇄ result) on the sidebar just by looking at it.
Author: astail / Status: enabled

Commands (1) — click a usage to drop it into your chat box:
 ▸ /villagerscope [on|off|status]
     Toggles the trade sidebar on/off.
     Permission: villagerscope.use [You: allowed ✔]
```

- **Usage** — the `usage` from `plugin.yml`; click to insert it into your chat box.
- **Description** — the `description` from `plugin.yml`.
- **Aliases** — shown when `aliases` are defined (e.g. `/ac`).
- **Permission** — the permission required, and whether **you currently hold it** (`✔` / `✖`).

---

## Command reference

| Command | Permission | Default | Description |
| --- | --- | --- | --- |
| `/astel [ <plugin> \| all \| help ]` | `astel.use` | everyone | Show list / details / help |

| Permission node | Default | Description |
| --- | --- | --- |
| `astel.use` | `true` (everyone) | Allows viewing command lists, usage and descriptions via `/astel` |

Astel never changes server state (it is a read‑only signboard). It has no config and no state, so there is no `reload`.

---

## How it works

- On enable it only registers `/astel`. No scheduled tasks, no listeners.
- On `/astel` it calls `Bukkit.getPluginManager().getPlugins()`, reads each `PluginDescriptionFile` (i.e. `plugin.yml`) for `name` / `version` / `description` / `authors` / `commands`, and formats them into Adventure components.
- `/astel` (no args) shows only plugins whose main class starts with `io.github.astail` (astail plugins). `/astel all` shows every plugin on the server (except Astel itself).

### Known limitations

- Only commands declared in the `commands:` section of `plugin.yml` are shown. Commands registered dynamically from code (not in `plugin.yml`) do not appear — all astail plugins declare their commands in `plugin.yml`.
- The "astail plugin" test is the main‑class package prefix (`io.github.astail`). Plugins built under a different groupId appear under `/astel all`.

---

## Deploying to a server

1. Build with `./deploy.sh` (see [Build](#build)); output is `target/Astel-1.0.0.jar`.
2. Put that jar into the server's `plugins/`.
3. Restart (or first‑start) the server.
4. Run `/astel` in‑game.

---

## Build

Requires JDK 25 + Maven (on macOS: `brew install openjdk@25 maven`).

```bash
./deploy.sh
# or
mvn -B clean package
```

This produces `target/Astel-1.0.0.jar`. `paper-api` is `provided`, so it is not bundled into the jar.

---

## License

[MIT License](LICENSE) © 2026 astail
