# One Anime Block: Legends Edition

A One Block mod for **Minecraft Java 1.20.1 with Forge**. The block under you always stays a grass block. Breaking it gives you resources, and from time to time an item from the Legends: Anime mod you have installed.

This mod contains no files from Legends: Anime. It only tells the game to drop items that the installed mod adds.

## Get the .jar

GitHub builds it after every change.

1. Open the **Actions** tab and wait for the green tick.
2. Open **Releases** on the right side of the repository page.
3. Download `one-anime-block-legends-1.20.1-1.1.0.jar`.

## Mods you need

All for Forge 1.20.1, on the server and for every player:

- [Legends: Anime](https://modrinth.com/mod/legends-anime)
- [Legends Mod: Core](https://modrinth.com/mod/legends-mod-core)
- [AzureLib](https://modrinth.com/mod/azurelib)

Put them and this mod's `.jar` in the `mods` folder of a Forge 1.20.1 game folder. Do not mix them with Fabric mods. KubeJS is not needed. If you used the KubeJS version before, remove `one_anime_block_legends.js`, or both will run at once.

On a server, friends need the three Legends mods. This mod itself is only required on the server.

## Play

Create a world and set **World Type** to **One Anime Block**. The island starts when you join. In any other world, stand where you want the block and type `/oneblock start`.

## The deathmatch

After every 30 minutes of play, all players are taken to the **Celestial Colosseum**. Everyone starts on a white ring, and the border closes in on the glowing star circle in the middle.

- **Ember zone:** lava under glass, ruined pillars, a giant sword
- **Frost zone:** ice crystals to hide behind
- **Sakura zone:** cherry trees, a pond with a red bridge, a shrine
- **Neon zone:** dark towers, light strips and a big screen

Nobody loses items. Whoever is defeated watches the rest. The last fighter wins 3 Legends items, and then everybody goes back to where they were. It needs two players. Alone, `/oneblock deathmatch start` gives you a practice round.

The arena cannot be broken, and it is repaired before every match. In a world you already have, back it up first. The arena is added when you open the world with the new version.

## Commands (operators, or cheats on)

| Command | What it does |
|---|---|
| `/oneblock status` | Progress, and how many Legends items were found |
| `/oneblock start` | Starts, or restarts, at the block under your feet |
| `/oneblock legends` | Drops one Legends item, for testing |
| `/oneblock wave` | Calls a group of enemies |
| `/oneblock nextarc` | Finishes the current arc |
| `/oneblock deathmatch start` | Starts a deathmatch in 10 seconds |
| `/oneblock deathmatch stop` | Ends it, or restarts the 30 minute clock |
| `/oneblock list` | Writes every item it can drop to `logs/latest.log` |

## Settings

`config/one_anime_block-common.toml` appears after the first start. Every setting has an explanation. The deathmatch settings are the minutes between matches (0 turns them off), how long the border takes to close, and the size of the prize.

## Releasing a new version

Change `mod_version` in `gradle.properties` and push. GitHub builds it and adds it to Releases.
