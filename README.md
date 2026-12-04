# FPV Drone Mod (Minecraft 1.20.1, Forge)

Adds an FPV drone mob.

- Spawn it with the **FPV Drone Spawn Egg** (Creative tab: Spawn Eggs).
- **Right click** the drone to take control. The camera moves into the drone (first person only, no F5). **Shift** to leave.
- **W / A / S / D** fly. W flies where you look, so look down to dive.
- **Space** up, **Ctrl** down.
- **Left click** drops the single stick of dynamite under the drone (fuse 2 seconds).
- To reload: right click an empty drone with **TNT**.
- The pilot is "remote": he is hidden and explosions next to the drone do not hurt him.

Multiplayer server note: set `allow-flight=true` in `server.properties`, otherwise the server may kick the pilot for "flying".

## Build

Push to GitHub. The workflow in `.github/workflows/build.yml` builds the mod.
Download the finished `.jar` from **Actions -> latest run -> Artifacts -> fpvmod**.
Put the jar into the `mods` folder of Minecraft 1.20.1 with Forge 47.x.
