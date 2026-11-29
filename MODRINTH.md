<center>

# 🌲 SurvivalPlus

**Homes, teleports, graves and quality-of-life tweaks for survival.**

Server-side first — vanilla players can join. Install it on the client too for keybinds, sort buttons, a grave waypoint and a homes & warps menu.

</center>

---

## ✨ Why SurvivalPlus?

- 🖥️ **Works server-side only.** Drop it on a Fabric server and every feature works for every player. Nobody has to install anything.
- 🎮 **Optional client extras.** Players who also install the mod get keybinds, buttons and menus on top.
- 🏠 **Works in singleplayer.** Install it like any other mod.
- ⚙️ **Everything is configurable.** Every feature can be switched off, and all numbers and messages can be changed.
- 🔐 **Permission-mod friendly.** Uses the Fabric Permission API, so mods like LuckPerms can control every command.

---

## 🧭 Teleports & Homes

- **Homes:** `/sethome`, `/home`, `/delhome`, `/homes` (3 per player by default)
- **Warps:** `/warp`, `/warps`. Ops manage them with `/setwarp` and `/delwarp`
- **Spawn:** `/spawn`, and ops can use `/setspawn`
- **Back:** `/back` returns you to where you were before your last teleport or death
- **Teleport requests:** `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny`, with clickable chat buttons

> ⏱️ Teleports have a **3-second warmup** (don't move) and a **30-second cooldown**. Ops skip both.

## 💀 Death & Graves

- **Graves:** your items go into a chest where you die. Right-click or break it to get them back.
  - Only you can open it for **15 minutes**. After that, anyone can.
  - Explosions can't destroy it, and it's saved through restarts.
- **Death compass:** points to your grave after you respawn, and disappears once the grave is collected.
- **Keep XP on death**, plus a **death location** message.

## 🌾 Farming & Gathering

- **Right-click harvest:** harvest and replant fully grown wheat, carrots, potatoes, beetroot and nether wart.
- **Tree feller** (sneak + axe on a log) and **vein miner** (sneak + pickaxe on an ore).
  - Both use durability per block and stop before your tool breaks.
  - Player-built log structures without natural leaves are left alone.
- **Fast leaf decay**
- **Bonemeal** works on sugar cane, cactus and nether wart.
- **Saplings plant themselves** when dropped.

## 📦 Inventory

- **Sorting:** double-click or shift + right-click an empty slot to sort your inventory, a chest, barrel, shulker box or ender chest. Works **without** the client mod.
- **Quick stack:** `/quickstack` puts items into chests within 8 blocks that already hold them. Your hotbar is left alone.
- **Trash can:** `/trash` opens a bin, and ops can turn signs into public trash cans with `/trash sign`.

## 🛠️ Quality of Life

- 😴 **One-player sleep:** one player in bed skips the night and clears the weather.
- 🐾 **Pet protection:** you can't hurt your own tamed pets by accident. Sneak if you really mean to.
- 🖼️ **Invisible item frames:** right-click a frame with shears to hide it.
- 🔄 **Villager trade re-roll:** get new trades, but only before anyone has traded with that villager, so it can't be farmed.
- 🛏️ **Phantom reset:** right-click any bed, even during the day, to reset the phantom timer.
- 🪢 **Leash villagers**
- 🧪 **XP bottling:** sneak + right-click an enchanting table with glass bottles to turn 10 XP points into a bottle o' enchanting.
- 🟢 **Slime chunk finder:** right-click with a slimeball.
- 🗿 **Mob heads:** zombies, skeletons, creepers, piglins and the dragon have a 2.5% drop chance (+1% per Looting level). Players have a 25% chance when killed by a player.
- 🔥 **Spawner pickup:** mine a spawner with Silk Touch to keep it, mob included. It drops no XP, so it can't be farmed.
- 📊 `/playtime` and `/seen`

---

## 🎮 Client Extras (optional)

Change any key in **Options → Controls → Key Binds → SurvivalPlus**.

| Key | What it does |
|---|---|
| <kbd>Middle Mouse</kbd> *(in an inventory)* | Sort the part of the screen under your mouse |
| <kbd>H</kbd> | Homes & warps menu: click to teleport, set a home or delete one |
| <kbd>G</kbd> | Show or hide the grave waypoint (arrow + distance) |
| <kbd>V</kbd> | Turn tree feller & vein miner on or off (no sneaking needed) |
| *Unbound* | Quick stack to nearby chests |

You also get:
- **⇅ Sort** and **⇪ Quick stack** buttons on your inventory, chests, barrels and shulker boxes
- A **⟳ Re-roll** button above the villager trading screen
- A **trash slot** next to your hotbar: click it with an item to delete it, or right-click it with an empty cursor to get the last deleted item back

<details>
<summary>ℹ️ Why do Sort and Pick Block both show up red in Controls?</summary>

The sort key shares middle mouse with Pick Block, so Controls may show both in red. That's expected: both still work, because sorting only happens inside inventories. Middle-click still picks blocks in the world.

</details>

---

## 📋 Commands & Permissions

<details>
<summary>Click to see every command and its permission node</summary>

| Command | What it does | Permission (default) |
|---|---|---|
| `/sethome [name]`, `/home [name]` (`/h`), `/delhome <name>`, `/homes` | Homes | `survivalplus.home` (everyone) |
| `/warp <name>`, `/warps` | Server warps | `survivalplus.warp` (everyone) |
| `/setwarp <name>`, `/delwarp <name>` | Manage warps | `survivalplus.setwarp` (op) |
| `/spawn` | Teleport to spawn | `survivalplus.spawn` (everyone) |
| `/setspawn` | Set the world spawn | `survivalplus.setspawn` (op) |
| `/back` | Return to your last location | `survivalplus.back` (everyone) |
| `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny` | Teleport requests | `survivalplus.tpa` (everyone) |
| `/sort` | Sort your inventory | `survivalplus.sort` (everyone) |
| `/quickstack` (`/qs`) | Quick stack to nearby chests | `survivalplus.quickstack` (everyone) |
| `/trash` (`/bin`) | Open a bin | `survivalplus.trash` (everyone) |
| `/trash sign` | Make a trash sign | `survivalplus.trash.create` (op) |
| `/playtime [player]` (`/pt`) | Play time | `survivalplus.playtime` (everyone) |
| `/seen <player>` | Last online | `survivalplus.seen` (everyone) |
| `/survivalplus reload` (`/sp`) | Reload config and data | `survivalplus.admin` (op) |

**Extra nodes:** `survivalplus.bypass.warmup`, `survivalplus.bypass.cooldown`, `survivalplus.homes.unlimited`, `survivalplus.reroll`

Without a permission mod, "everyone" nodes are allowed for all players and "op" nodes need operator level 2.

</details>

---

## ⚙️ Configuration

Everything lives in `config/survivalplus.properties`. Every feature can be switched off, and all numbers and messages can be changed. Settings added in later versions are appended automatically without touching your values.

## 📥 Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) **0.20.1+** for Minecraft **26.3**.
2. Install [Fabric API](https://modrinth.com/mod/fabric-api).
3. Put SurvivalPlus in the `mods/` folder of your **server**. Players can also add it to their own `mods/` folder for the client extras.
4. **Java 25** is required.

---

<center>

🐛 Found a bug or have an idea? [Open an issue on GitHub](https://github.com/IsolatedHunter/survivalplus/issues)

</center>
