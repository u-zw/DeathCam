# DeathCam

A client-side Fabric mod for **Minecraft 26.2** that turns the death screen into something useful.
After you die you can fly around your death spot in a free camera, see exactly what you lost, walk around as a ghost, and even earn a "Second Chance": a client-side extra life with working hotbar, hunger, air and tools.

Everything runs on your own client. Nothing is added to the server, other players never see any of it, and the mod does not need to be installed server-side.

> **Version:** 1.13.42 · **Minecraft:** 26.2 · **Loader:** Fabric 0.19.5+ · **Fabric API:** 0.160.0+26.2 · **Java:** 25 · **License:** MIT

---

## Contents
1. [Installation](#installation)
2. [Quick start](#quick-start)
3. [Controls](#controls)
4. [Features](#features)
5. [Settings menu](#settings-menu)
6. [Compatibility](#compatibility)
7. [Known limitations](#known-limitations)
8. [Troubleshooting](#troubleshooting)
9. [Building from source](#building-from-source)
10. [Version history](#version-history)

---

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) **0.19.5 or newer** for Minecraft **26.2**.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 26.2 (0.160.0+26.2 or newer).
3. Put `deathcam-<version>.jar` and the Fabric API jar into your `.minecraft/mods` folder.
4. Start the game with the Fabric profile. Java 25 is required.

## Quick start

1. Die in any world (singleplayer or multiplayer).
2. On the death screen click **Freecam**. Fly around with `WASD`.
3. Press `F10` to open the DeathCam menu. Click **Reanimate** to walk on the ground as a ghost, then **Second Chance** for a client-side extra life.
4. Press `E` (or your "Return to Death Screen" key) at any time to go back to the death screen and respawn normally.

## Controls

| Key | Action |
| --- | --- |
| `W` `A` `S` `D` | Move (fly in freecam, walk when reanimated) |
| `Space` / `Shift` | Up / down in freecam. Jump / crouch when reanimated |
| `Ctrl` | Faster in freecam, sprint when reanimated |
| Mouse | Look around |
| Left click | Swing (and mine, punch ghosts, when in Second Chance) |
| Right click | Place, use or throw the item in your hand (Second Chance) |
| `F10` | Open or close the DeathCam menu (while in freecam) |
| `F12` | Open or close the **Lost items** screen |
| `E` | Return to the death screen (default; rebindable) |
| `F5` | Third person, to see your ghost body |

All three DeathCam keys can be changed in the menu or under *Options → Controls*.

---

## Features

### Freecam
- Fly freely around the place you died, through walls and into caves.
- Adjustable speed (0 to 5) with a slider or by typing a value; optional smooth acceleration.
- An optional information panel shows your coordinates, distance from where you died and current speed.
- Vanilla smart cave-culling is switched off while in freecam to prevent terrain flicker underground.
- You can only see chunks the server has already sent. The mod cannot load more.

### Lost items
- While you are alive the mod keeps a record of your inventory and XP.
- After you die (the items still drop as normal) open **Lost items** from the death screen, with `F12`, or from the menu to see exactly what you were carrying.
- The record lasts until your next death or until you leave the world.

### Reanimate
Click **Reanimate** in the menu and your camera becomes a ghost body that walks on the ground. You stay dead on the server.

- Vanilla-style movement: walking, sprinting, jumping, step-up on slabs and stairs, swimming (sprint forward to swim where you look), and hopping out of water.
- **Crouching** with `Shift`: lowered pose and camera, slower speed, no ledge falls, and a 1.5-block hitbox so you can squeeze through low gaps.
- Press `F5` to see your ghost: a red-outlined copy of your real skin with walking, swimming, crouching and swinging animations.
- Air is simulated, so the bubble bar drains and refills while you swim. This costs nothing unless Second Chance is on.

### Second Chance
Turn on **Second Chance** (needs Reanimate) and you get a client-side extra life with ten hearts.

**Your gear comes back, locally.** A copy of your lost items appears in your hotbar and hands, and your lost XP fills the XP bar. Your real inventory is restored when Second Chance ends. Hotbar, bubbles and XP bar are vanilla's own.

**You can be hurt by almost everything** and the damage follows vanilla rules, including difficulty scaling and a short invulnerability window after each hit:
- Falls, drowning, starvation, burning (fire and lava keep burning you after you leave them), and the void.
- Melee hits (damage is rebuilt from the attacker's weapon, so a diamond sword hurts far more than a fist), arrows and other projectiles.
- Explosions (end crystals, TNT, creepers, fireballs, beds) with vanilla's distance falloff and body-wide shielding: a crystal sitting on a platform above you hurts much less.
- Cactus, magma blocks, lit campfires, sweet berry bushes, wither roses, lightning and evoker fangs.
- Hits knock you back. Armor you wear reduces melee, arrow, explosion and contact damage.

**Hunger follows vanilla's rules:** sprinting, swimming, jumping and taking damage cost exhaustion; saturation drains before food; you cannot sprint at 6 food or less; you regenerate when well fed and starve at zero (limited by difficulty).

**When the hearts run out** you are returned to the death screen, now titled **"You died, again."** A totem of undying in your hand saves you once.

#### Using items in Second Chance
All of this happens only on your screen:

| Item | What it does |
| --- | --- |
| Blocks | Place with right click, mine by holding left click (vanilla break times). Changes stay if the server redraws the area |
| Water / lava buckets | Pour (liquid flows, makes stone and obsidian where they meet) and scoop sources back up |
| Food | Hold right click to eat and refill hunger |
| Potions / milk | Hold to drink. Healing, harming, regeneration, poison, swiftness, fire resistance and water breathing work |
| Bows / crossbows | Hold to draw, release to shoot an arrow from your inventory |
| Snowballs, eggs, splash potions, XP bottles, wind charges, tridents | Thrown projectiles with a visible flight and impact |
| Ender pearl | Teleports you where you look, for 5 damage |
| Flint and steel / fire charge | Light fires and TNT (primed TNT explodes after four seconds) |
| Armor | Right click to wear it; visible on your ghost |
| Hoes, shovels, axes | Till soil, make paths, strip logs |
| End crystals | Can be placed only on obsidian, crying obsidian or bedrock. Punch one to detonate it |
| Boats | Place on water, then right click to sail (`W/S` move, `A/D` steer, `Shift` to leave) |
| Containers | Chests, barrels and the like you opened earlier can be viewed as you last saw them |
| Anything else | `Shift` + right click places a client-side "ghost" copy. Punch it to pick it back up |

### Item report
The first time you enter freecam the mod writes `config/deathcam-items.txt`, listing every registered item (including modded ones) and what it can do in Second Chance.

---

## Settings menu

Open it with `F10` while in freecam.

| Control | Effect |
| --- | --- |
| Speed slider and box | Freecam speed from 0 to 5 |
| Reanimate | Walk as a ghost instead of flying |
| Second Chance | Client-side extra life (requires Reanimate) |
| Smooth movement | Gradual acceleration in freecam |
| HUD | Show or hide the information panel |
| Hand | Show or hide your first-person hand in freecam |
| View lost items | Open the lost-items screen |
| Key buttons | Rebind the menu key, lost-items key and return-to-death-screen key (click, then press a key; `Esc` cancels) |
| Reset keybinds | Restore the default keys |

Settings are saved to `config/deathcam.properties`. Key bindings are stored by Minecraft itself and also appear under *Controls*.

---

## Compatibility
- **Servers:** client-side only. While you are a ghost, vanilla attack and use clicks are cancelled before they are sent, so the server never receives odd packets from your dead player.
- **Camera mods:** works alongside Freecam and Freelook style mods; DeathCam yields the camera to them.
- **Crystal-speed mods:** a ghost end crystal removed early by such a mod still detonates.

## Known limitations
- Second Chance is purely visual to everyone else: you cannot hurt real mobs or players, open real containers or change the server world.
- Not supported: riding minecarts, fishing rods, shields, maps, books, spyglasses, brushes, shears and bone meal.
- The client cannot see unloaded chunks, and cannot read chests it has not opened.
- Potion strength levels, enchantments, status effects and critical hits are not modelled in damage calculations.

## Troubleshooting
- Useful diagnostics are written to the game log with a `[deathcam]` prefix (`latest.log`).
- If the game complains about the config file, delete `config/deathcam.properties`; it is recreated with defaults.
- If a feature does nothing after a Minecraft update, the mod disables it instead of crashing; please include `latest.log` when reporting.

## Building from source
Requires JDK 25.

```
gradle wrapper --gradle-version 9.5.1
./gradlew build          # Windows: .\gradlew.bat build
```
The finished jar is in `build/libs`.

---

## Version history

**1.13.x**
- 1.13.43: ender pearls are really thrown (visible flight, any direction, no block needed below); you teleport where they land.
- 1.13.42: boats glide instead of stepping, fall when driven off the shore, and a popped totem shows the game's own floating totem with no message.
- 1.13.41: you can hit mobs in Second Chance: they take vanilla weapon damage (crits, cooldown, knockback), play the game's own hurt and death animation, and drop their usual items and experience orbs (only you see them). Mobs are put back the way the server has them when Second Chance ends.
- 1.13.40: vanilla sounds for everything you do in Second Chance (footsteps, swimming, splash, landing, hurt/fire/drown/fall, placing and hitting blocks, buckets, fire, tools, throwing, bows, pearls, armor, totems, burp), the eat/drink/bow-pull animation for potions, milk and bows, and the XP bar is only hidden while the mod is active, so the mod leaves your normal living game alone.
- 1.13.39: sprinting kicks up the crumbs of the block under you (vanilla's sprint dust) instead of white puffs.
- 1.13.38: a camera mod (Freecam...) now starts at your ghost body instead of the dead body.
- 1.13.37: crystal blast damage: exposure rays start a hair inside your body (a ray along the floor no longer counts as blocked) and a failure in the damage code is logged instead of silently skipping the hit.
- 1.13.36: the hotbar no longer keeps bobbing after you pick up an item (the pop animation is now counted down while Second Chance is on).
- 1.13.35: eating plays the game's own animation, sound and food particles for every food, and takes the food's real eating time.
- 1.13.34: back to the original heart textures, with vanilla's damage animation (white blinking outlines, pale lost hearts, low-health jitter).
- 1.13.33: Second Chance hearts are vanilla's own (hit blink, low-health shake), fed by the ghost body's health.
- 1.13.32: vanilla knockback values: blasts add (1 - distance) x exposure away from the centre, projectiles push 0.4, sprinting melee hits push 0.9 instead of 0.4.
- 1.13.31: blocks you mine or blow up in Second Chance drop an item only you can see, with the game's own item physics. Walk into it to pick it up (ores, stone and dirt drop what they do in survival; explosions drop about 1 in power blocks).
- 1.13.30: the first-person hand no longer stays off screen in Second Chance (falls back to the mod's own equip animation when the game's is stuck lowered).
- 1.13.29: sprint jumping no longer jitters the camera (the body is no longer flagged as sprinting on the ground; sprint puffs are spawned directly).
- 1.13.28: fixed the build (ParticleEngine.destroy/crack don't exist in 26.2). Explosion debris now uses puffs, mining shows the vanilla crack overlay.
- 1.13.27: particles in Second Chance (sprint and landing dust, mining chips, explosion clouds and debris, ender pearl and totem effects, torches, lava and campfires around you) and the game's own reload indicator and hand animation.
- 1.13.25: Second Chance hotbar and drowning bubbles are vanilla's own again.
- 1.13.19 to 1.13.24: end crystal placement rules and vanilla explosion exposure, mod-compatibility fixes, performance work, remembered containers, inventory guard.
- 1.13.0 to 1.13.18: items usable client-side (throwables, bows, potions, armor, tools, boats), "Hand" switch, return-to-death-screen key, knockback, fire, flowing liquids.

**1.12.x**: ghost items for every item, scooping buckets, explosion and item use (end crystals, TNT, ender pearls, totems), "You died, again." screen.

**1.8.x to 1.11.x**: Second Chance (originally "Super Death"), local tools and gear, vanilla hunger and bubbles, vanilla damage, real crouching.

**1.0 to 1.7**: freecam, lost items, Reanimate ghost body, settings menu.
