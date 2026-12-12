# Architecture

Package root: `dev.cube.client`

| Package | Purpose |
|---|---|
| `core` | Module, Setting, Category, ModuleManager (no Minecraft imports, unit-testable) |
| `config` | Profiles, JSON storage |
| `gui` | ClickGUI and reusable widgets (panel, slider, toggle, color picker, theme) |
| `module.hud` / `module.visual` / `module.player` | One class per feature |
| `cosmetics` | Catalog, rarity, equip state, editor, renderer layer, 3D preview |
| `emotes` | Emote data, wheel, animation playback |
| `nametag` | Name tag styles and animations |
| `creator` | Creator list, signature verification |
| `integration` | Spotify (OAuth PKCE), Discord RPC, skin lookup, Auction Mod bridge |
| `optimizer` | Profiles Quality / Balanced / Performance / Extreme, frame-time monitor |

## Rules
1. Every feature is a `Module` with a unique id; the registry rejects duplicates.
2. Modules do no work while disabled.
3. A module that throws is disabled, the game keeps running.
4. Settings are typed and clamped; bad config values are ignored.
5. Secrets (tokens) are never written to profiles.
6. Creator status comes from a list signed with the owner's private key. The client holds only the public key, so players cannot add themselves.
7. Gameplay-affecting modules stay cosmetic or client-side display only, no anti-cheat bypasses.

## Build order
1. Core + config (done)
2. ClickGUI shell and theme, then HUD framework and first HUD modules
3. Visual and QoL modules
4. Name tags, then cosmetics renderer, then editor
5. Emotes
6. Integrations (Discord, Spotify, skins)
7. FPS Optimizer
8. Creator Program with backend, Auction Mod merge
