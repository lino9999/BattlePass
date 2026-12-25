<div align="center">

<img width="760" src="https://art.maximjsx.com/api/banner?title=BattlePass&font=bungee&backdrop=halftone&align=left&colors=ffd23f,ffb01f&background=2b1650,3a1d6e,53289e&edge=pixel&style=3d&subtitle=Daily%20missions,%20seasons%20and%20rewards&height=260" alt="BattlePass: daily missions, seasons and rewards">

A battle pass for Paper and Spigot servers, with a free and a premium reward track you edit in the game.

[![Version](https://img.shields.io/modrinth/v/battlepass-lino9999?label=version&color=53289e)](https://modrinth.com/plugin/battlepass-lino9999)
[![Downloads](https://img.shields.io/spiget/downloads/125992?label=downloads&color=53289e)](https://www.spigotmc.org/resources/battlepass.125992/)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20to%2026.3-ffb01f)](#installation)
[![Java](https://img.shields.io/badge/Java-21%20%7C%2025-ffb01f)](#installation)
[![License](https://img.shields.io/badge/license-MIT-ffb01f)](LICENSE)

<a href="https://www.spigotmc.org/resources/battlepass.125992/"><img height="46" src="https://art.maximjsx.com/api/button?text=Download&color=ffb01f&look=raised&icon=box" alt="Download"></a>
<a href="https://buymeacoffee.com/lino9999"><img height="46" src="https://art.maximjsx.com/api/button?text=Buy%20me%20a%20coffee&color=53289e&look=raised&icon=coffee" alt="Buy me a coffee"></a>

[SpigotMC](https://www.spigotmc.org/resources/battlepass.125992/) | [Modrinth](https://modrinth.com/plugin/battlepass-lino9999) | [Placeholders](Placeholders.md) | [Changelog](CHANGELOG.md) | [Report a bug](https://github.com/lino9999/BattlePass/issues)

</div>

## How it works

```mermaid
flowchart LR
    M["7 daily missions"] --> XP
    D["Daily reward<br/>200 XP"] --> XP
    E["XP events<br/>/bp event 2x 1h"] -.->|multiply| XP
    XP -->|"200 XP per level"| L["54 levels"]
    L --> F["Free track"]
    L --> P["Premium track"]
    XP --> T["Top 10 of the day"]
    T -->|"10 to 1 coins"| C["Battle Coins"]
    C --> S["Shop"]
```

Every number in the diagram is a default you can change. A season lasts 30 days or until the start of the next month, and with the season rotation on, each season brings its own set of rewards.

| Progress | Shop | Daily reward |
|---|---|---|
| ![Menu with level 2 of 54, 194 of 200 XP and the time left in the season](https://cdn.modrinth.com/data/Fnh0JM8j/images/ea59c46166ea041157b5019563423d9127ef495a.png) | ![Shop where a money pack costs 75 Battle Coins](https://cdn.modrinth.com/data/Fnh0JM8j/images/dcc90840b8bee59a2162766654beeb5110bbda65.png) | ![Daily reward of 200 XP, already claimed](https://cdn.modrinth.com/data/Fnh0JM8j/images/944d99da2d3dd581c86ea155ad631a3de955d88d.png) |

## What you can set up

| Part | Details |
|---|---|
| Missions | New random missions every day, how many is up to you. 18 types such as mining, crafting, fishing, farming, killing mobs, trading, enchanting, breeding, dealing or taking damage, walking and playtime. One mission can accept several targets, so "mine iron" also counts deepslate iron ore |
| Levels | How many there are, a multiplier per level (`experience.xp-multiplier`) and a cap (`experience.max-xp-per-level`) |
| Seasons | Reset every month or after a set number of days. With the rotation, each reward set has its own file in `seasons/` |
| Rewards | Drag items from your inventory into the free or premium track of any level, for any season, even while another one is running |
| Battle Coins and shop | Payouts for the top 10, with your own amounts and interval, spent on items, XP boosts or commands |
| Special items | Premium voucher, coin token, experience elixir and XP event beacon, from `/bp giveitem` or as rewards |
| XP events | A server-wide multiplier with a boss bar countdown |
| Worlds and messages | Turn missions off in some worlds (`missions.disabled-worlds`), and set how long progress stays in the action bar |
| Texts and menus | Every message in `messages.yml`, every menu item in `config.yml`, with custom model data for resource packs |
| Storage | SQLite by default, MySQL if you want it |

Missions and rewards are edited in menus, so you don't have to touch a YAML file. If you prefer files, a mission looks like this:

```yaml
kill-zombies:
  type: KILL_MOB
  target: ZOMBIE
  additional-targets:
    - ZOMBIE_VILLAGER
    - DROWNED
    - HUSK
  display-name: "Kill <amount> Zombies"
  min-required: 15
  max-required: 40
  min-xp: 150
  max-xp: 250
  weight: 10
```

> [!NOTE]
> MySQL stores the progress, but servers sharing one database are not synchronized live.

Works with [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) for scoreboards, tab and chat, and with [MythicMobs](https://www.spigotmc.org/resources/mythicmobs.5702/) for missions against custom mobs. Both are optional.

## Installation

1. Download the BattlePass jar from [SpigotMC](https://www.spigotmc.org/resources/battlepass.125992/) or [Modrinth](https://modrinth.com/plugin/battlepass-lino9999).
2. Put it in `plugins/` and restart the server.
3. Open the menu with `/bp`. `config.yml`, `messages.yml`, `missions.yml` and `shop.yml` are created on the first start.

| Server | Java |
|---|---|
| Paper or Spigot 1.21.11 | 21 |
| Paper or Spigot 26.x, up to 26.3 | 25 |

Paper has no published 26.1 build, and its 26.1.1 build is alpha.

<details>
<summary>Updating an existing server</summary>

1. Stop the server and back up `plugins/BattlePass/` and the database, including MySQL if you use it.
2. Replace the old jar with the new one. Only one BattlePass jar may be in the folder.
3. Keep your config and data files, start the server and check the log.

Databases are migrated at startup. If MySQL reports an `ALTER` permission error, allow the plugin's database account to change its tables and restart.

Golden apple and block missions accept names entered in the editor more reliably. Use `BREAK_BLOCK` for breaking blocks and `PLACE_BLOCK` for placing them, `MINE_BLOCK` only counts ores. New blocks exist only on server versions that include them.

</details>

<details>
<summary>Building from source</summary>

With Java 21 and Maven, run `mvn clean package`. It runs the regression tests and puts the jar in `target/`. The version comes from `pom.xml`, Maven also writes it into `plugin.yml`.

</details>

## Commands

`/battlepass`, `/bp` and `/pass` are the same command. Players need `battlepass.use`, everything below the first two rows needs `battlepass.admin`.

| Command | What it does |
|---|---|
| `/bp` | Open the menu |
| `/bp help` | Show the help |
| `/bp edit rewards season <number>` | Edit the rewards of one season |
| `/bp giveitem <type> <player> <amount>` | Give `premium`, `coins`, `levelboost` or `xpevent` |
| `/bp event <multiplier> <duration>` | Start an XP event, for example `/bp event 2x 1h` |
| `/bp stopevent` | Stop it |
| `/bp addpremium <player>`, `/bp removepremium <player>` | Give or take the premium pass |
| `/bp addxp <player> <amount>`, `/bp removexp <player> <amount>` | Give or take XP |
| `/bp addcoins <player> <amount>`, `/bp removecoins <player> <amount>` | Give or take Battle Coins |
| `/bp excludefromtop <player>`, `/bp includetop <player>` | Hide or show someone in the leaderboard |
| `/bp resetplayer <name>` | Reset one player |
| `/bp reset missions` | Roll new daily missions |
| `/bp reset season` | Reset the progress of the whole season |
| `/bp reload` | Reload the config files |

<img width="640" src="https://github.com/user-attachments/assets/1ed73a90-6776-4746-a52a-7c57d4389cf9" alt="The BattlePass command list in chat">

## Placeholders

| Placeholder | Shows |
|---|---|
| `%battlepass_level%` | Current level |
| `%battlepass_xp_progress%` | XP in this level, such as 50/200 |
| `%battlepass_premium_status%` | Active or Inactive |
| `%battlepass_season_time%` | Time left in the season |
| `%battlepass_current_season%` | Number of the current season |
| `%battlepass_coins%` | Battle Coins |
| `%battlepass_daily_reward_available%` | Yes or No |
| `%battlepass_xp_event_multiplier%` | Multiplier of the running event, such as 2x |

The rest are in [Placeholders.md](Placeholders.md).

## For developers

`BattlePassXPGainEvent` fires whenever a player gains XP. Listen to it to change the amount or cancel it, for example for your own multipliers.

## Support

BattlePass is free and open source, and it is developed and maintained in my spare time. If this plugin saves you time or helps your server grow, consider [buying me a coffee](https://buymeacoffee.com/lino9999). Every donation keeps the updates coming and helps me invest even more time into new features.

For a [bug report](https://github.com/lino9999/BattlePass/issues), include the Minecraft version, the Paper or Spigot build, the BattlePass version, the mission settings and the error log. Remove passwords and private data first.

<div align="center">
<sub><a href="LICENSE">MIT</a> | Made with ❤️ by Lino</sub>
</div>
