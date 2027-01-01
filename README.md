# One Anime Block: Legends Edition

A One Block mod for **Minecraft Java 1.20.1 with Forge**. The block under you always stays a grass block. Breaking it gives you resources, and from time to time an item from the Legends: Anime mod you have installed.

This mod contains no files from Legends: Anime. It only tells the game to drop items that the installed mod adds.

## Get the .jar

GitHub builds it after every change.

1. Open the **Actions** tab and wait for the green tick.
2. Open **Releases** on the right side of the repository page.
3. Download `one-anime-block-legends-1.20.1-1.0.0.jar`.

## Mods you need

All for Forge 1.20.1, on the server and for every player:

- [Legends: Anime](https://modrinth.com/mod/legends-anime)
- [Legends Mod: Core](https://modrinth.com/mod/legends-mod-core)
- [AzureLib](https://modrinth.com/mod/azurelib)

Put them and this mod's `.jar` in the `mods` folder of a Forge 1.20.1 game folder. Do not mix them with Fabric mods. KubeJS is not needed. If you used the KubeJS version before, remove `one_anime_block_legends.js`, or both will run at once.

On a server, friends need the three Legends mods. This mod itself is only required on the server.

## Play

Create a world and set **World Type** to **One Anime Block**. The island starts when you join. In any other world, stand where you want the block and type `/oneblock start`.

## Commands (operators, or cheats on)

| Command | What it does |
|---|---|
| `/oneblock status` | Progress, and how many Legends items were found |
| `/oneblock start` | Starts, or restarts, at the block under your feet |
| `/oneblock legends` | Drops one Legends item, for testing |
| `/oneblock wave` | Calls a group of enemies |
| `/oneblock nextarc` | Finishes the current arc |
| `/oneblock list` | Writes every item it can drop to `logs/latest.log` |

## Settings

`config/one_anime_block-common.toml` appears after the first start. Every setting has an explanation.

## Releasing a new version

Change `mod_version` in `gradle.properties` and push. GitHub builds it and adds it to Releases.
