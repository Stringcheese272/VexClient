# VexClient

A clean, fast Fabric client for Minecraft with 40+ built-in modules: a HUD you arrange yourself, PvP tools, custom skies, a music widget, themes, fonts and shareable setting profiles.

**This branch: Minecraft 26.1 (26.1, 26.1.1 and 26.1.2)**

| Branch | Minecraft | Java |
|---|---|---|
| [`1.21.11`](../../tree/1.21.11) | 1.21.11 | 21 |
| [`26.1`](../../tree/26.1) | 26.1, 26.1.1, 26.1.2 | 25 |
| [`26.2`](../../tree/26.2) | 26.2 | 25 |
| [`26.3`](../../tree/26.3) | 26.3 | 25 |

Each branch holds the full source for its Minecraft version.

## Download

- Website: https://vexclient.dev
- Modrinth: https://modrinth.com/mod/vexclient
- Discord: https://dc.vexclient.dev

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the VexClient jar for your version in your `mods` folder.
3. Launch the game with the Fabric profile and press **Right Shift** to open the menu.

## Build from source

Requires Java 25.

```
git clone -b 26.1 https://github.com/Stringcheese272/VexClient.git
cd VexClient
./gradlew build
```

The jar is written to `build/26.1/libs/vexclient-1.3+26.1.jar`.

This branch is set to build 26.1 (`mc=` in `gradle.properties`). The 26.x versions share one codebase: `versions/<mc>/` holds the few files that differ, and `./gradlew build -Pmc=<version>` builds any of them (e.g. `-Pmc=26.3`).

## What's inside

- **HUD:** Keystrokes, CPS, FPS, Ping, Coordinates, Armor, Potion and Totem counters, Reach, Combo, Speed, Clock and more. Drag and resize everything.
- **PvP:** Custom crosshair, hit color, hitboxes, block highlight, nametags, totem pop counts, PvP Visuals (low shield and fire, small totem pop, no nausea or darkness, no pumpkin blur).
- **Visuals:** Skys (18 custom skies), Item Physics, Motion Blur, Fullbright, No Fog, Glint Color and more.
- **Utility:** Zoom, Freelook, TNT Timer, and a music widget for whatever is playing on your PC.
- **Profiles:** Save your settings to your account, share them with an ID, and browse public ones.

## License

See [LICENSE](LICENSE).
