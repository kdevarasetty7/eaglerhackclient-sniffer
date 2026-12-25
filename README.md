## Current status (system config on-hold)
Untested. Eaglercraft brand detection depends on your proxy setup
(EaglerXBungee / EaglercraftXServer) and may not work on all versions.
Use at your own risk. Issues and pull requests welcome.

## Features
- Staff alert when a flagged client joins
- `/hacks list` shows currently flagged players
- `/hacks check <player>` checks one player
- `/hacks reload` reloads the config
- Optional auto-kick (set `action: kick` in config.yml)
- Flagged brand list is editable without recompiling

## Requirements
- Spigot or Paper 1.8.8 backend server
- Java 8+
- For Eaglercraft 1.8.9 players: EaglerXBungee or EaglercraftXServer in front

## Installation
1. Download the jar from the **Releases** page
2. Put it in your server's `plugins/` folder
3. Restart the server
4. Edit `plugins/EaglerHackClientSniffer/config.yml` to add brand keywords
5. Run `/hacks reload`

## Permissions
| Permission | Description |
|---|---|
| `hackdetect.use` | Receive alerts and use `/hacks` |
| `hackdetect.exempt` | Never flagged or kicked |

## Building from source
    mvn clean package

The jar will be in `target/`.

## Limitations
The client brand is self-reported, so modified clients can fake it.
This only catches clients that don't hide their brand. The default
keyword list is just examples, so check your console logs for the real
brand strings and add them to the config.

## License
MIT

## Status
Untested. Eaglercraft brand detection depends on your proxy setup
(EaglerXBungee / EaglercraftXServer) and may not work on all versions.
Use at your own risk. Issues and pull requests welcome.
