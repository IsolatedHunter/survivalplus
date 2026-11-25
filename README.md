# SurvivalPlus

A [Paper](https://papermc.io) plugin for **Minecraft 26.3** that adds homes, teleports and quality-of-life tweaks for survival servers.

## Features

### Homes & teleports
| Command | What it does | Permission (default) |
|---|---|---|
| `/sethome [name]` | Save a home at your location | `survivalplus.home` (everyone) |
| `/home [name]` (`/h`) | Teleport to a home | `survivalplus.home` |
| `/delhome <name>` | Delete a home | `survivalplus.home` |
| `/homes` | List your homes | `survivalplus.home` |
| `/spawn` | Teleport to spawn | `survivalplus.spawn` (everyone) |
| `/setspawn` | Set spawn to your location | `survivalplus.setspawn` (op) |
| `/tpa <player>` | Ask to teleport to a player | `survivalplus.tpa` (everyone) |
| `/tpahere <player>` | Ask a player to teleport to you | `survivalplus.tpa` |
| `/tpaccept [player]`, `/tpdeny [player]` | Answer a request (clickable buttons in chat) | `survivalplus.tpa` |
| `/survivalplus reload` (`/sp`) | Reload config and homes | `survivalplus.admin` (op) |

Teleports have a **warmup** (stand still for 3s) and a **cooldown** (30s). Ops skip both
(`survivalplus.bypass.warmup`, `survivalplus.bypass.cooldown`). Players can have 3 homes
(`survivalplus.homes.unlimited` removes the limit).

### Quality of life
- **Right-click harvest:** right-click a fully grown wheat, carrot, potato, beetroot or nether wart crop to harvest it and replant it automatically. Sneak to turn this off temporarily.
- **One-player sleep:** one player in bed skips the night and clears the weather.
- **Keep XP on death.**
- **Death location:** players are told where they died.

Every feature, number and message can be changed in `plugins/SurvivalPlus/config.yml`.

## Requirements
- **Java 25** (Minecraft 26.x needs it). For example, [Temurin 25](https://adoptium.net/temurin/releases/?version=25).
- Paper server **26.3**

## Build
```bash
./gradlew build
```
The jar is written to `build/libs/SurvivalPlus-1.0.0.jar`. Copy it into your server's `plugins/` folder.

## Test on a local server
```bash
./gradlew runServer
```
This downloads Paper 26.3 into `run/` and starts it with the plugin installed. The first time, open
`run/eula.txt`, read the [Minecraft EULA](https://aka.ms/MinecraftEULA), set `eula=true` and run it again. Connect
to `localhost` in Minecraft 26.3.

## Project layout
```
src/main/java/com/isolatedhunter/survivalplus/
├── SurvivalPlus.java     main class: registers commands and listeners
├── command/              one class per command
├── home/HomeManager      saves homes to homes.yml
├── teleport/             warmup/cooldown (TeleportService) and /tpa requests (TpaManager)
├── listener/             crop harvest, sleep, death
└── util/Messages         MiniMessage text from config.yml
src/main/resources/
├── plugin.yml            plugin info and permissions
└── config.yml            default settings and messages
```
