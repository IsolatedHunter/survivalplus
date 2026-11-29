# SurvivalPlus

A **Fabric** mod for **Minecraft 26.3** (and newer, where possible) that adds homes, teleports, graves and
quality-of-life tweaks for survival.

- **Server-side:** install it on a Fabric server and every feature works for every player. Players don't need to install anything; vanilla clients can join.
- **Client-side (optional):** players who also install it get keybinds, sort buttons, a grave waypoint and a homes & warps menu.
- **Singleplayer:** install it like any mod and everything works.

> The old Paper plugin version is kept on the [`paper-plugin`](https://github.com/IsolatedHunter/survivalplus/tree/paper-plugin) branch.

## Install
1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1+ for Minecraft 26.3, plus [Fabric API](https://modrinth.com/mod/fabric-api) (any version for 26.3).
2. Put `SurvivalPlus-2.2.0.jar` in the `mods/` folder of the **server**. Players can optionally put the same jar in their own `mods/` folder for the client extras.
3. Java 25 is required (Minecraft 26.x needs it).

## Commands
| Command | What it does | Permission node (default) |
|---|---|---|
| `/sethome [name]`, `/home [name]` (`/h`), `/delhome <name>`, `/homes` | Homes (3 per player) | `survivalplus.home` (everyone) |
| `/warp <name>`, `/warps` | Server warps | `survivalplus.warp` (everyone) |
| `/setwarp <name>`, `/delwarp <name>` | Manage warps | `survivalplus.setwarp` (op) |
| `/spawn` | Teleport to spawn | `survivalplus.spawn` (everyone) |
| `/setspawn` | Set the world spawn | `survivalplus.setspawn` (op) |
| `/back` | Return to where you were before your last teleport or death | `survivalplus.back` (everyone) |
| `/tpa <player>`, `/tpahere <player>`, `/tpaccept`, `/tpdeny` | Teleport requests (clickable buttons) | `survivalplus.tpa` (everyone) |
| `/sort` | Sort your inventory | `survivalplus.sort` (everyone) |
| `/quickstack` (`/qs`) | Put items from your inventory (not the hotbar) into nearby chests, barrels and shulker boxes that already hold them | `survivalplus.quickstack` (everyone) |
| `/trash` (`/bin`) | Open a bin; items left inside are deleted when you close it | `survivalplus.trash` (everyone) |
| `/trash sign` | Turn the sign you're looking at into a public trash can | `survivalplus.trash.create` (op) |
| `/playtime [player]` (`/pt`), `/seen <player>` | Play time / last online | `survivalplus.playtime`, `survivalplus.seen` (everyone) |
| `/survivalplus reload` (`/sp`) | Reload config and data | `survivalplus.admin` (op) |

Teleports have a 3-second warmup (don't move) and a 30-second cooldown. Ops skip both (`survivalplus.bypass.warmup`,
`survivalplus.bypass.cooldown`) and can have unlimited homes (`survivalplus.homes.unlimited`).

Permissions use the Fabric Permission API, so permission mods such as LuckPerms can change any of them.
Without a permission mod, "everyone" nodes are allowed for all players and "op" nodes need operator level 2.

## Features
- **Right-click harvest:** right-click fully grown wheat, carrots, potatoes, beetroot or nether wart to harvest and replant it.
- **One-player sleep:** one player in bed skips the night and clears the weather.
- **Keep XP on death** and a **death location** message.
- **Graves:** your items go into a chest where you die. Right-click or break it to get them back.
  - Only you can open it for 15 minutes; after that, anyone can.
  - Explosions can't destroy it, and it's saved through restarts.
- **Death compass:** points to your grave after you respawn, and disappears once the grave is collected.
- **Tree feller** (sneak + axe on a log) and **vein miner** (sneak + pickaxe on an ore).
  - Both use durability per block and stop before your tool breaks.
  - Log builds without natural leaves are left alone.
- **Fast leaf decay**, **bonemeal for sugar cane, cactus and nether wart**, and **saplings that plant themselves**.
- **Inventory sorting:** double-click or shift + right-click an empty slot in your inventory, a chest, barrel, shulker box or ender chest. This works without the client mod.
- **Mob heads:** zombies, skeletons, creepers, piglins and the dragon have a 2.5% chance (+1% per Looting level); players have a 25% chance when killed by a player.
- **Spawner pickup:** mine a spawner with a Silk Touch pickaxe to keep it with its mob. No XP is dropped, so it can't be farmed.
- **Trash can:** `/trash`, or a trash sign made with `/trash sign`.
- **Quick stack:** `/quickstack` (or the ⇪ button with the client mod) sends items to chests within 8 blocks that already have them.
- **Pet protection:** you can't hurt your own tamed pets by accident. Sneak if you really mean to.
- **Invisible item frames:** right-click an item frame with shears to hide the frame; do it again to show it.
- **Villager trade re-roll:** a ⟳ button above the trading screen (client mod) gives a villager new trades. This only works before anyone has traded with it, so trades can't be farmed. Permission `survivalplus.reroll`.
- **Phantom reset:** right-click any bed (even in the daytime) to reset the phantom timer.
- **Leash villagers:** villagers can be put on a lead. Boats can already be leashed in vanilla 26.3.
- **XP bottling:** sneak + right-click an enchanting table with glass bottles to turn 10 XP points into a bottle o' enchanting.
- **Slime chunk finder:** right-click with a slimeball to see if you're standing in a slime chunk.

Every feature can be switched off, and all numbers and messages changed, in `config/survivalplus.properties`.
Settings added in later versions are appended automatically without touching your values.

## Client extras (optional)
Change any key in **Options → Controls → Key Binds → SurvivalPlus**.

| Key (default) | What it does |
|---|---|
| **Middle mouse** (in an inventory) | Sort the part of the screen under the mouse: your inventory or the chest. This only applies inside inventories, so middle-click still picks blocks in the world. |
| **H** | Homes & warps menu: click to teleport, set a new home, or delete one |
| **G** | Show or hide the grave waypoint (arrow + distance at the top of the screen) |
| **V** | Turn tree feller & vein miner on (no sneaking needed) or off |
| *(none, set your own)* | Quick stack to nearby chests (in the world or in an inventory) |

Sort buttons (⇅) and quick stack buttons (⇪) also appear on your inventory, chests, barrels and shulker boxes, and a re-roll button (⟳) appears above the villager trading screen.

**Trash slot:** a small bin slot sits just right of the hotbar on your inventory and every container screen. Click it with an item to delete it. Made a mistake? Right-click it with an empty cursor to get the last deleted item back (until you log out). Players without the client mod can still use `/trash` and trash signs.
The sort key shares middle mouse with Pick Block, so Controls may show both in red. That's expected: both still work, because sorting only happens inside inventories.
On servers without SurvivalPlus, the keys just show a short message.

## Build
```bash
./gradlew build
```
The jar is in `build/libs/`.

## Automated tests
`src/gametest` has 16 in-game tests covering sorting, crop harvest, graves, spawners, tree feller, homes, the trash slot,
quick stack, pet protection, item frames, XP bottling, trade re-roll, villager leads and the phantom reset. Running them starts a headless Minecraft server, which means accepting the
[Minecraft EULA](https://aka.ms/MinecraftEULA), so they only run when you ask:
```bash
./gradlew runGameTest -PacceptEula
```

## Project layout
```
src/main/java/.../survivalplus/   runs on the server (and in singleplayer)
  core/      config, messages, permissions, teleports, /tpa
  command/   all commands
  feature/   gameplay features
  grave/     graves (saved in <world>/survivalplus/graves.json)
  data/      homes, warps, players (saved in <world>/survivalplus/)
  net/       messages to/from the optional client mod
  mixin/     the few places Fabric has no event for (death drops, XP, click sorting, spawners, explosions)
src/client/java/.../client/       optional client extras (keys, sort buttons, waypoint, menu)
src/gametest/java/                automated in-game tests
```

## Newer Minecraft versions
The mod is marked as compatible with Minecraft 26.3 **and newer**, and it mostly uses Fabric API events, which
usually keep working across updates. A big Minecraft update can still break it. If it crashes on a new version,
rebuild it against that version: change `minecraft_version` and `fabric_api_version` in `gradle.properties`.

## License
[MIT](LICENSE)
