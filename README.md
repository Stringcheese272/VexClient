# VexClient

A clean, fast client mod for Minecraft with 80+ built-in modules: a HUD you arrange yourself, PvP tools, custom skies, a music widget, themes, fonts and shareable setting profiles. Runs on **Fabric, Quilt, NeoForge and Forge**.

**This branch: Minecraft 1.21.9**

| Branch | Minecraft | Java |
|---|---|---|
| [`1.21.9`](../../tree/1.21.9) | 1.21.9 | 21 |
| [`1.21.10`](../../tree/1.21.10) | 1.21.10 | 21 |
| [`1.21.11`](../../tree/1.21.11) | 1.21.11 | 21 |
| [`26.1`](../../tree/26.1) | 26.1, 26.1.1, 26.1.2 (NeoForge and Forge: 26.1.2) | 25 |
| [`26.2`](../../tree/26.2) | 26.2 | 25 |
| [`26.3`](../../tree/26.3) | 26.3 | 25 |
| [`26.4`](../../tree/26.4) | 26.4, 26.4.1 (no Quilt yet) | 25 |

Each branch holds the full source for its Minecraft version.

## Download

- Website: https://vexclient.dev (pick your loader, then your version)
- Launcher: the VexClient Launcher installs everything for you
- Discord: https://dc.vexclient.dev

## Install

- **Fabric:** put [Fabric API](https://modrinth.com/mod/fabric-api) and the VexClient jar in your `mods` folder.
- **Quilt:** same as Fabric: the Fabric jar plus Fabric API (or Quilted Fabric API).
- **NeoForge / Forge:** put the `-neoforge` or `-forge` jar in your `mods` folder. Nothing else is needed.

Press **Right Shift** in game to open the menu.

## Build from source

Requires Java 21. The shared code is in `common/`; `fabric/`, `neoforge/` and `forge/` each add that loader's entry point and metadata.

This branch holds `1.21.11/` (the shared code), `1.21.10/` and `1.21.9/`. Each older version only keeps the files that differ, plus `version.properties`, whose `rewrite.N` lines rename things that changed between Minecraft versions. Build from the `1.21.9` folder:

```
git clone -b 1.21.9 https://github.com/Stringcheese272/VexClient.git
cd VexClient/1.21.9
./gradlew build
```

Jars: `1.21.9/fabric/build/libs/` (Fabric and Quilt), `1.21.9/neoforge/build/libs/` and `1.21.9/forge/build/libs/`. Build one loader with `./gradlew :forge:build` (or `:fabric`, `:neoforge`).

## What's inside

- **HUD:** Keystrokes, CPS, FPS, Ping, Coordinates, Armor, Potion and Totem counters, Reach, Combo, Speed, Clock and more. Drag and resize everything.
- **PvP:** Custom crosshair, hit color, hitboxes, block highlight, nametags, totem pop counts, PvP Visuals (low shield and fire, small totem pop, no nausea or darkness, no pumpkin blur).
- **Visuals:** Skys (18 custom skies), Item Physics, Motion Blur, Fullbright, No Fog, Glint Color and more.
- **Utility:** Zoom, Freelook, TNT Timer, Waypoints, Clips, and a music widget for whatever is playing on your PC.
- **Profiles:** Save your settings to your account, share them with an ID, and browse public ones.

## License

See [LICENSE](LICENSE).
