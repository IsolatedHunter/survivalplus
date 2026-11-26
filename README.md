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
| `/back` | Return to where you were before your last teleport or death | `survivalplus.back` (everyone) |
| `/tpa <player>` | Ask to teleport to a player | `survivalplus.tpa` (everyone) |
| `/tpahere <player>` | Ask a player to teleport to you | `survivalplus.tpa` |
| `/tpaccept [player]`, `/tpdeny [player]` | Answer a request (clickable buttons in chat) | `survivalplus.tpa` |
| `/trash` (`/bin`) | Open a trash can. Anything left inside is deleted when you close it | `survivalplus.trash` (everyone) |
| `/sort` | Sort your inventory | `survivalplus.sort` (everyone) |
| `/playtime [player]` (`/pt`) | How long someone has played | `survivalplus.playtime` (everyone) |
| `/seen <player>` | When someone was last online | `survivalplus.seen` (everyone) |
| `/survivalplus reload` (`/sp`) | Reload config and homes | `survivalplus.admin` (op) |

Teleports have a **warmup** (stand still for 3s) and a **cooldown** (30s). Ops skip both
(`survivalplus.bypass.warmup`, `survivalplus.bypass.cooldown`). Players can have 3 homes
(`survivalplus.homes.unlimited` removes the limit).

### Quality of life
- **Right-click harvest:** right-click a fully grown wheat, carrot, potato, beetroot or nether wart crop to harvest it and replant it automatically. Sneak to turn this off temporarily.
- **One-player sleep:** one player in bed skips the night and clears the weather.
- **Keep XP on death.**
- **Death location:** players are told where they died.
- **Death compass:** when you respawn, you get a compass that points to your grave (or where you died). It disappears once you collect your grave.
- **Graves:** your items go into a chest where you died. Right-click or break it to get them back. Only you can open it for 15 minutes (ops with `survivalplus.graves.bypass` can open it any time). Explosions can't destroy it.
- **Tree feller:** sneak and break a log with an axe to chop the whole tree. Log builds without natural leaves are left alone.
- **Vein miner:** sneak and mine an ore with a pickaxe to mine the whole connected vein.
  - Both use tool durability per block and stop before your tool would break.
- **Fast leaf decay:** leaves vanish within a second once a tree is cut.
- **More bonemeal:** bonemeal also grows sugar cane, cactus and nether wart.
- **Sapling replant:** saplings lying on dirt or grass plant themselves after 8 seconds.
- **Inventory sorting:** with nothing on your cursor, **double-click an empty slot** (or **shift + right-click an empty slot**) in your inventory, a chest, a barrel, a shulker box or an ender chest to merge and sort it. Your hotbar isn't touched.
- **Spawner pickup:** mine a spawner with a Silk Touch pickaxe to pick it up. Placing it again keeps the mob type. Spawners give no XP when picked up.
- **Trash signs:** an op writes `[Trash]` on the first line of a sign to make a public trash can (needs `survivalplus.trash.create`). Anyone can right-click it to open the bin. The sign is waxed so it can't be edited.
- **Mob heads:** zombies, skeletons, creepers, piglins and the dragon have a 2.5% chance (+1% per Looting level) to drop their head. Players have a 25% chance when killed by another player.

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
├── teleport/             warmup/cooldown, /tpa requests and /back
├── feature/              crop harvest, sleep, death, death compass, tree feller/vein miner,
│                         leaf decay, bonemeal, sapling replant, sorting, mob heads
├── grave/                grave chests (saved to graves.yml)
└── util/                 config messages and inventory sorting
src/main/resources/
├── plugin.yml            plugin info and permissions
└── config.yml            default settings and messages
```
