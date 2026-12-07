# DeathCam

**A client-side Fabric mod for Minecraft 26.2 that makes dying less painful.**

When you die, DeathCam lets you fly around the spot where it happened, shows exactly what you lost, and can even give you a temporary extra life to go and get your things back.

> **Version:** 1.13.70 · **Minecraft:** 26.2 · **Loader:** Fabric 0.19.5+ · **Fabric API:** 0.160.0+26.2 · **Java:** 25 · **License:** MIT

**It is client-side only.** Nothing is installed on the server, other players cannot see it, and it gives you no real advantage: everything described below happens on your own screen.

---

## Contents
1. [What it does](#what-it-does)
2. [Installation](#installation)
3. [Quick start](#quick-start)
4. [Controls](#controls)
5. [Features](#features)
6. [Settings menu](#settings-menu)
7. [Compatibility](#compatibility)
8. [Known limitations](#known-limitations)
9. [FAQ and troubleshooting](#faq-and-troubleshooting)
10. [Building from source](#building-from-source)
11. [Version history](#version-history)

---

## What it does

DeathCam has three modes, each building on the one before. You never have to use more than you want.

| Mode | What it is | When to use it |
| --- | --- | --- |
| **Freecam** | A free-flying camera at your death spot. | Look around, find your items, check whether it is safe to go back. |
| **Reanimate** | A ghost body that walks on the ground, with normal Minecraft movement. | Get a feel for the way back without risking your real character. |
| **Second Chance** | A client-side extra life: a copy of your gear, ten hearts, hunger, armor, potions and tools. | Practise the run back, or just play on while you wait to respawn. |

You stay dead on the server the whole time. When you press the return key you land on the normal death screen and respawn as usual.

**Words used in this guide**
- *Client-side*: it only exists on your computer. The server never hears about it.
- *Ghost*: your see-through stand-in body while you are reanimated.
- *Vanilla*: how the unmodded game behaves. The mod copies vanilla's rules wherever it can.

---

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) **0.19.5 or newer** for Minecraft **26.2**.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 26.2 (0.160.0+26.2 or newer).
3. Put `deathcam-<version>.jar` and the Fabric API jar into your `.minecraft/mods` folder.
4. Start the game with the Fabric profile. Java 25 is required.

## Quick start

1. Die in any world (singleplayer or multiplayer).
2. On the death screen click **Freecam**, then fly around with `W` `A` `S` `D`.
3. Press `F10` to open the DeathCam menu.
   - Click **Reanimate** to walk as a ghost.
   - Then turn on **Second Chance** for the extra life.
4. Press `E` at any time to go back to the death screen and respawn normally.

Tip: switch on **Death marker** in the menu to get a red beam that points to your body from anywhere.

## Controls

| Key | Action |
| --- | --- |
| `W` `A` `S` `D` | Move (fly in freecam, walk when reanimated) |
| `Space` / `Shift` | Up / down in freecam. Jump / crouch when reanimated |
| `Ctrl` | Faster in freecam, sprint when reanimated |
| Mouse | Look around |
| Left click | Swing (and mine or hit things in Second Chance) |
| Right click | Place, use or throw the item in your hand (Second Chance) |
| `Q` / `Ctrl+Q` | Drop one item / the whole stack (Second Chance) |
| `F10` | Open or close the DeathCam menu (while in freecam) |
| `F12` | Open or close the **Lost items** screen |
| `E` | Return to the death screen (default; rebindable) |
| `F5` | Third person, to see your ghost body |

The menu, lost-items and return keys can be changed in the menu. All DeathCam keys can also be changed under *Options → Controls*.

---

## Features

### Freecam
- Fly freely around the place you died, through walls and into caves.
- Adjustable speed (0 to 5) with a slider or by typing a value; optional smooth acceleration.
- An optional information panel shows your coordinates, distance from where you died and current speed.
- Vanilla smart cave-culling is switched off while in freecam to prevent terrain flicker underground.
- You can only see chunks the server has already sent. The mod cannot load more.

### Spectating other players
In freecam, open the F10 menu, type a player's name in the **Spectate** box (the start of the name is enough) and press the button. You then see the world through that player's eyes and follow them wherever they go. Press the button again (it reads "Stop spectating") to return to freecam.

- You see the item they hold in your first-person hand, and the vanilla hotbar shows a **guess** of their hotbar: the server only tells your client what is in their hands, so the mod remembers every item it has seen them hold and places it in a slot. Treat it as a hint, not as fact.
- Their hearts are real. Hunger and XP are not known to your client, so those show defaults.
- Freelook-style camera mods work while spectating, so you can look around them.
- Only players your client has loaded (inside your render distance) can be spectated. Spectating does not work while reanimated.

### Dropping and pickups
- **Drop key:** `Q` throws one item of the slot you hold, `Ctrl+Q` the whole stack, with vanilla's throw velocity. Thrown items cannot be picked up again for two seconds. An item that does not fit in your inventory is thrown too.
- **Item physics:** drops fall, bounce and slide with the game's own item physics, merge with other stacks within half a block, burn in lava (netherite items and nether stars survive), vanish in the void and despawn after five minutes.
- **Block drops:** the tool matters. Silk Touch drops the block itself (and shears do for leaves), Fortune multiplies ore drops, leaves drop saplings, sticks and apples, gravel drops flint, and Efficiency and Aqua Affinity change how fast you mine.

### Signs, books and maps
- **Signs:** place one and the vanilla sign editor opens; right click an existing sign to edit it. Edits stay on your screen.
- **Books:** right click a book and quill to write in it (Sign and close turns it into a written book); right click a written book to read it.
- **Maps:** right click a filled map to view it full screen. The server only sends a map's pixels while you hold it or see it in a frame while alive, so a map you never saw may show up empty.

### Seeing other players' ghosts
When you are dead and in freecam or reanimated, you can see other DeathCam users' reanimated ghosts on the same server, with their name, skin, pose and held item. It is purely visual: no hits, no items, nothing real changes.

A Minecraft server only carries its own packets, so ghost positions go through a small relay program that someone has to host (like cosmetic mods do with their own backend):

1. On any machine with Java 17 or newer, run `java tools/relay/Relay.java 25599` and open that TCP port.
2. Everyone who wants to see each other adds the same line to `config/deathcam.properties`: `relay=your.host:25599`
3. Players are matched by the server address they joined with, so you only see ghosts from your own server.

What the relay learns: the server address, your Minecraft name and UUID, and your ghost's position while you are reanimated. It stores nothing. Names are not verified, so someone could pretend to be another player's name. The feature is off while `relay` is empty, in singleplayer, and when *Other ghosts* is switched off in the menu.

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
| Potions / milk | Hold to drink. Every potion works: its real effects, levels and durations are read from the item (vanilla and modded). Milk clears all effects. See *Potion effects* below |
| Bows / crossbows | Hold to draw, release to shoot an arrow from your inventory |
| Snowballs, eggs, XP bottles, wind charges, tridents | Thrown projectiles with a visible flight and impact |
| Splash / lingering potions | Thrown; splash potions affect you by distance (closer = stronger and longer), lingering potions leave a cloud that shrinks over 30 seconds and doses you once a second |
| Ender pearl | Teleports you where you look, for 5 damage |
| Flint and steel / fire charge | Light fires and TNT (primed TNT explodes after four seconds) |
| Armor | Right click to wear it; visible on your ghost |
| Hoes, shovels, axes | Till soil, make paths, strip logs |
| End crystals | Can be placed only on obsidian, crying obsidian or bedrock (nothing happens on other blocks). Punch one to detonate it |
| Boats | Place on water, then right click to sail (`W/S` move, `A/D` steer, `Shift` to leave) |
| Containers | Chests, barrels and the like you opened earlier can be viewed as you last saw them |
| Anything else | `Shift` + right click places a client-side "ghost" copy. Punch it to pick it back up |

### Potion effects
Effects are read from the potion itself and shown in a list at the top right with their level and time left. Modelled like vanilla:

| Effect | What it does |
| --- | --- |
| Speed / Slowness | +20% / -15% walking speed per level (Slowness VII freezes you) |
| Haste / Mining Fatigue | Faster / much slower block breaking |
| Strength / Weakness | +3 / -4 damage per level on your hits |
| Instant Health / Instant Harming | Heal 4 / hurt 6 hit points, doubling each level |
| Regeneration / Poison / Wither | Heal, hurt (poison never kills) or hurt (wither can kill) on vanilla's timing, faster at higher levels |
| Resistance | 20% less damage per level (not against the void or starvation) |
| Fire Resistance | No burning, no fire or lava damage |
| Water Breathing / Conduit Power | Air never runs out underwater (Conduit Power also mines like Haste II) |
| Jump Boost | Higher jumps and safer falls |
| Slow Falling / Levitation | Floaty fall with no fall damage / drift upwards |
| Dolphin's Grace | Faster swimming |
| Absorption / Health Boost | Golden bonus hearts / extra hearts (a second row appears above ten) |
| Hunger / Saturation | Faster hunger drain / refills food |
| Invisibility | Your ghost body disappears |
| Blindness | The screen goes dark |
| Others (Luck, Nausea, Night Vision, Glowing, Darkness, omens, Weaving, Oozing, Infested, Wind Charged...) | Tracked and listed, but have no effect without a server |

A totem of undying now clears your effects and gives Regeneration II, Absorption II and Fire Resistance like vanilla.

### Terrain, elytra and combat
Second Chance uses vanilla's numbers for the world around you:

| Thing | What happens |
| --- | --- |
| Ladders, vines, scaffolding | Climb with forward or `Space`, hold `Shift` to stay put |
| Cobwebs, sweet berry bushes | Slow you down a lot; falling into a cobweb cancels fall damage |
| Honey block | Slows you, halves your jumps and lets you slide down its sides slowly |
| Soul sand | Slows you |
| Slime block, beds | Bounce you (slime cancels fall damage unless you crouch) |
| Ice, packed ice, blue ice, slime | Real block friction: slippery on ice, sticky on slime |
| Bubble columns | Magma lifts you, soul sand drags you down |
| Elytra | Jump in mid-air while falling to glide. Look up to climb, down to dive. Firework rockets boost you. Wall crashes hurt, and the elytra wears down |
| Boats on land | Slow on normal ground, very fast on ice |
| Armor | Reduces damage and wears down. Protection, Fire/Blast/Projectile Protection, Feather Falling and Thorns count |
| Shield | Hold right click to block melee hits and arrows from the front. Axes disable it for 5 seconds |
| Weapons | Sharpness, Fire Aspect, Knockback, Looting, sword sweep attacks (Sweeping Edge) and extra knockback when sprinting. Tools, weapons and bows lose durability (Unbreaking counts) |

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
| Hand | Show or hide your first-person hand in freecam (always shown when reanimated) |
| Death marker | Show or hide the red beam and distance that point to where you died |
| Other ghosts | Show or hide other DeathCam users' ghosts (needs a relay, see above) |
| Spectate and name box | Follow a named player (freecam only) |
| View lost items | Open the lost-items screen |
| Key buttons | Rebind the menu key, lost-items key and return-to-death-screen key (click, then press a key; `Esc` cancels) |
| Reset keybinds | Restore the default keys |

The menu fits any window size: on a short window it splits into two columns (or squeezes together on a very small one).

Settings are saved to `config/deathcam.properties`. Key bindings are stored by Minecraft itself and also appear under *Controls*.

---

## Compatibility
- **Servers:** client-side only. While you are a ghost, vanilla attack and use clicks are cancelled before they are sent, so the server never receives odd packets from your dead player.
- **Camera mods:** works alongside Freecam and Freelook style mods; DeathCam yields the camera to them.
- **Crystal-speed mods:** a ghost end crystal removed early by such a mod still detonates.

## Known limitations
- Everything in Second Chance is local: the server never sees your hits, the damage you take, or your ghost, and mobs keep targeting your real (dead) body. That cannot change without a server-side mod.
- Second Chance is purely visual to everyone else: you cannot hurt real mobs or players, open real containers or change the server world.
- Not supported: riding minecarts or horses, fishing rods, spyglasses, brushes, shears and bone meal. Tipped arrows do not carry their potion effect, and golden apples and stews do not give their effects.
- The client cannot see unloaded chunks, and cannot read chests it has not opened.
- Only the enchantments listed above are modelled (others, such as Smite, Bane of Arthropods, Respiration or Depth Strider, do nothing).
- Shields do not block explosions, and thorns only works against mobs.

## FAQ and troubleshooting

**Is this a cheat? Can I get banned?**
It is built so that it should not give you an advantage: it only changes what your own screen shows, and it cancels attack and use clicks before they are sent while you are a ghost. It still does not change what any server's rules say, so if a server bans client mods or free cameras, follow its rules.

**Do my items really come back?**
No. Second Chance works on a *copy* of your items, shown on your screen only. Your real items are wherever the game dropped them. Use the Lost items screen and the death marker to find them.

**Why can I not see part of the world?**
Your client can only show chunks the server has already sent. DeathCam cannot load more.

**Where are the settings saved?**
In `config/deathcam.properties`. If the game complains about this file, delete it and it is recreated with defaults.

**Something does nothing after a Minecraft update.**
The mod switches a broken feature off instead of crashing. Useful diagnostics are written to the game log (`latest.log`) with a `[deathcam]` prefix. Please include that file when reporting a problem.

---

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
- 1.13.70: while spectating, the first-person arm plays the spectated player's animations: swings, throwing XP bottles and other items, eating, drinking and drawing a bow.
- 1.13.69: while spectating, the first-person arm uses the spectated player's skin instead of yours.
- 1.13.68: fixed the build error in the sign editor (the text box has no filter setting in 26.2; long lines are now cut to 90 pixels instead).
- 1.13.67: README rewritten to be friendlier for new players: an overview of the three modes, a short glossary, an FAQ and an up-to-date settings table.
- 1.13.66: camera mods such as Freelook now work while spectating, so you can look around the spectated player.
- 1.13.65: spectating now shows vanilla's own hotbar for the spectated player. The server never sends their hotbar, so it is a guess built from the items seen in their hand (a known item returns to its slot, a new one takes the first free slot). The first-person hand shows what they hold.
- 1.13.64: removed the Spectate `R` key; spectating is started from the F10 menu's name box only.
- 1.13.63: while spectating, the first-person hand now shows the spectated player's main hand and off hand items instead of yours.
- 1.13.62: Spectate button with a player name box in the F10 menu (freecam only): type a name (the start of it is enough) and press the button to look through that player's eyes; press it again to stop. The R key still cycles through nearby players.
- 1.13.61: fixed drinking and eating glitching like a hologram, especially while sprinting: the ghost body no longer finishes using the item by itself (it fought the hotbar and could consume the item twice), and using an item now ends sprinting and slows you to a fifth, like vanilla.
- 1.13.60: signs now use our own editor (vanilla's sent its text to a sign the server does not have, so edits never stuck): four lines, front/back, waxed signs are locked. Dropping: Q / Ctrl+Q drop key, items thrown with vanilla velocity and a two-second pickup delay, stack merging, lava and void destroy items, full inventories drop the overflow, tool-dependent block drops (Silk Touch, Fortune, shears, saplings, flint), Efficiency and Aqua Affinity.
- 1.13.59: fixed the build error in the sign code.
- 1.13.58: signs (placing opens the editor, click to edit), writable and written books, and a full-screen map view, all local to your screen. "Other ghosts" is on by default (it still needs a relay address).
- 1.13.57: other DeathCam users' ghosts are visible through a self-hosted relay (`tools/relay/Relay.java`, set `relay=host:port` in the config); new "Other ghosts" toggle in the menu.
- 1.13.56: boats: your seated body now faces along the boat (head turns up to 105 degrees), no walking legs or sprint dust while sailing, no fall damage after leaving a boat.
- 1.13.55: tridents have no cooldown: click as fast as you like, or hold right click to throw one every tick.
- 1.13.54: new Spectate key (`R`): look through other players' eyes from freecam, with the item they hold shown on screen. Removed the FOV slider (and the freecam FOV override) from the menu.
- 1.13.53: the settings menu now fits any window size (two columns on short windows). Fixed: webs no longer let you step up blocks at full speed, elytra wall crashes use the speed going into the wall, boat and ghost friction edge cases. README rewritten for terrain, elytra, shields, enchantments and potions.
- 1.13.52: terrain: ladders, vines and scaffolding climb; cobwebs and berry bushes slow you; honey and soul sand slow you (honey also halves jumps and slides you down walls); slime blocks and beds bounce you (slime cancels fall damage unless you crouch); ice and other blocks use their real friction; bubble columns lift or drag you. Elytra (jump in mid-air while falling, firework rockets boost, wall crashes hurt, wears down). Boats on land use the ground's friction (slow on land, fast on ice). Combat: Protection, Fire/Blast/Projectile Protection, Feather Falling and Thorns; armor, tools, bows, shields and elytra lose durability (Unbreaking aware); shields block frontal melee and arrows (axes disable them); Sharpness, Fire Aspect, Knockback, Looting, sword sweep attacks (Sweeping Edge) and sprint-knockback hits.
- 1.13.51: removed the "End crystals can only go on top of..." message (an invalid spot now just does nothing). Death marker redrawn: smooth anti-aliased beam with a glow, bright core, sky fade and gentle pulse, a diamond where your body lies, and a label that glides. Full potion support: effects are read from the potion item (all vanilla and modded potions), 30+ effects tracked, effect list on the HUD, splash falloff, lingering clouds, absorption and health boost hearts.
- 1.13.50: working offhand in Second Chance: the swap-hands key (F by default) swaps your held item with the offhand, the offhand shows in first person, a lost offhand item comes back, and an offhand totem saves you.
- 1.13.49: removed the older simple falling-sand/sugar-cane code that duplicated the new block physics.
- 1.13.48: block physics in Second Chance: sand, gravel, concrete powder and anvils fall when what is under them is removed, and unsupported plants, sugar cane, cactus, torches, rails and so on break (cascading up a column) and drop their item.
- 1.13.47: Second Chance uses the game's own hunger bar (textures, saturation shake) fed by the ghost body.
- 1.13.46: FOV slider in the menu (30-110, starts at your normal FOV; only applied while freecam / Second Chance is active and put back afterwards).
- 1.13.45: new "Death marker" switch in the menu (off by default): a red beam shooting up from your dead body with the distance in white. The "Hand" switch now only affects plain freecam; Reanimate and Second Chance always show the hand.
- 1.13.44: eating/drinking/bow animation reworked: the real player is only put in the "using item" pose while its hand is drawn (the game swallowed clicks and sent a release-item packet while it was truly using an item); the ghost body plays the sounds and crumbs.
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
