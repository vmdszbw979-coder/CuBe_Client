# CuBe Client 2.26.2 – Status

Target: Minecraft 1.21.11 · Fabric only · Java 21 · Gradle · Mojang mappings · everything free

**The mod has not been built or launched yet.** The environment used to write this code has no network, so Gradle and Minecraft could not run. Only the pure-Java logic (no Minecraft imports) was compiled and tested with plain `javac` (see `tests/README.md`, 181 checks, all passing). Run `./gradlew build` and `./gradlew runClient` on your machine and report errors.

Legend: TESTED = logic compiled and tested locally · WRITTEN = code exists, not built against Minecraft · PLANNED = not started

| Area | State | Notes |
|---|---|---|
| Gradle, fabric.mod.json, entrypoint | WRITTEN | Versions from research, unverified by a build |
| Module, Setting, ModuleManager | TESTED | Duplicates rejected, clamping, error isolation, keybinds, search |
| Profiles (save/load/rename/delete/import/export) | WRITTEN | Uses Gson; not run |
| CPS counter, combo tracker, speedometer (logic) | TESTED | HUD drawing PLANNED |
| Frame monitor (current/avg/min FPS, frame ms) | TESTED | Dashboard drawing PLANNED |
| Optimizer profiles, dynamic render distance (logic) | TESTED | Applying settings to Minecraft PLANNED; needs player consent, no FPS promises |
| Colour math, gradients | TESTED | |
| Name tag animations (11 styles, maths) | TESTED | Rendering above players PLANNED |
| Cosmetic store (equip, favorites, recents, presets) | TESTED | Catalog is empty; no models or textures yet |
| Cosmetic design layers (gradients, 4 directions, animations, alpha, brightness, saturation) | TESTED | Editor UI and 3D preview PLANNED |
| Emote wheel selection maths | TESTED | Animations and playback PLANNED |
| Creator registry (Ed25519 signed list, rollback protection) | TESTED | Owner signing tool and hosting PLANNED |
| Spotify PKCE helper | TESTED | Login flow, API calls and overlay PLANNED |
| Skin name validation and lookup URL | TESTED | HTTP call, preview, apply PLANNED |
| Drop Protection, Effects (kill / mace / totem pop, each with its own settings), Handheld Items Size (main/off hand, position, rotation), Dropped Item Scale, Totem Pop Size (style, duration, opacity, tint, position), Dropped Loot | PARTIAL | Every value is a saved, clamped setting, editable in the ClickGUI later. Logic tested. Not yet connected to the game: needs Minecraft hooks (mixins) and drawing code. Effects Ring and Burst: only the Shockwave maths exists |
| ClickGUI (pixel look, tabs, cards) | PLANNED | Design previews approved in chat |
| HUD modules, Visual modules, QoL modules | PLANNED | Six inert placeholders registered |
| Waypoints (data, distance, direction), notifications (queue, fade), themes (5 colour schemes, contrast checked), Format helpers (clock, day, compass, durability), auto-reconnect timing | TESTED | Drawing and game hooks PLANNED |
| Spotify overlay state (progress, marquee, name tag line), Discord presence text, Streamer Mode filter (hides IPs and coordinates) | TESTED | API calls, Discord connection and drawing PLANNED |
| Cosmetics shop UI, editor UI, 3D preview | PLANNED | Needs renderer and assets |
| Emotes (models, animations) | PLANNED | |
| Discord Rich Presence | PLANNED | |
| Streamer features | PLANNED | |
| Auction Mod integration | PLANNED | Waiting for your project files |

## Backend (optional, free hosting possible)
Needed for other players to see your cosmetics and for the Creator Program. Without it the client works locally only.

## Update (cosmetics model system, auction, pets, menu key)

| Feature | Status | Notes |
|---|---|---|
| Cosmetic model data (`tools/gen_models.py` -> `models.json`) | COMPLETE (data + loader + tests) | 49 models, 5 rarities incl. Mythic. 360 parts. Validated by `ModelLoader` (limits, palette checks). |
| `CosmeticCatalog` (group filter, search, rarity sort, paging) | COMPLETE (tested) | 35 checks in `CatalogTests`. |
| Rendering of models in Minecraft | PLANNED | Needs the Gradle build to work first. The web preview renders the same JSON. |
| Menu key | COMPLETE (logic) | Default Z, rebindable, saved in config. The in-game key hook is not built yet. |
| Auction pre-menu + 3D showcase | PARTIAL | Pure logic tested. Minecraft classes never compiled. |
| Slime pet logic | COMPLETE (logic) | Rendering in game planned. |
| Lyrics parser | PARTIAL | Provider not chosen. Not in `tests/run.sh` yet. |
| Duo emotes | PLANNED | Needs server sync. |

Nothing in this table has been built or started inside Minecraft: no network here. Run `./gradlew build` then `./gradlew runClient` and send the errors.
