# Stay in Character

[WCESIC on Modrinth](https://modrinth.com/mod/wcesic)

WCESIC is my add-on for [Warrior Cats Events](https://modrinth.com/mod/warrior-cats-events) by Klyonstar / Snowstar. It puts a player's roleplay status above their cat morph and beside their chat name. Clan colors also appear in chat, on nameplates and in the player list.

## History

| Milestone | Date |
| --- | --- |
| Original WCE project and [1.0.12 release](https://modrinth.com/mod/wcesic/version/2XnJPhB6) | July 18, 2026 |
| Clan leadership command, [1.1.3](https://modrinth.com/mod/wcesic/version/UdP2wjIE) | October 10, 2026 |
| [1.1.4](https://modrinth.com/mod/wcesic/version/No77l7Qk) released | December 27, 2026 |

The last published build targets Minecraft Java 1.21.1, NeoForge 21.1.235 or newer in the 21.1 series, and Warrior Cats Events 1.11.0 or newer. Install WCESIC, WCE and its dependencies on both the client and server.

## Commands

| Command | Effect |
| --- | --- |
| `/ic` or `/ooc` | Show the corresponding roleplay marker. |
| `/rpstatus off` or `/rpstatus clear` | Clear the roleplay marker. |
| `/afk` | Toggle AFK. You can also use `/afk on` and `/afk off`. |
| `/wce clan adminSetLeader <player>` | Transfer leadership and ownership to an online member of their existing clan. Requires permission level 3. |

AFK pauses thirst and incoming damage. Keyboard activity or movement clears AFK. The server remembers IC/OOC status by default. Set `rememberStatus` to false to stop saving it. The default `afkCooldownSeconds` is 10, with a range of 0 to 3600.

## What changed in 1.1.4

Updated the mod name, author credit and license in the mod metadata. The commands, saved statuses and network protocol are unchanged from 1.1.3.

## Build 1.1.4

Use JDK 21 and run `./gradlew build` or `.\gradlew.bat build`. Gradle downloads NeoForge 21.1.248, [WCE 1.12.2](https://modrinth.com/mod/pB9iyPat/version/k7zJS6Qi) and [GeckoLib 4.9.3](https://modrinth.com/mod/8BmcQJ2H/version/Grwn5rUB). The JAR lands in `build/libs`.

I restored this source from the published 1.1.3 JAR. It keeps the original mod ID, save keys and network protocol. The headless check covers saved status values and the initial client state. Rendering and multiplayer behavior still need an in-game check.
