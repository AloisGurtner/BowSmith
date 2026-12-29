# BowSmith 0.9.1

A server-side Paper plugin for Java 25. No client mod is needed. Enable the matching resource pack to see the artwork.

## Update

Install both the 0.9.1 plugin and the 0.9.1 resource pack. Back up your world before upgrading. Existing marked glass, stem and amethyst nodes convert to player heads when their chunks load. Disable older BowSmith packs. Keep your existing config.yml. The server caches effective loot probabilities on startup and rebuilds them on /bow reload. No drop rates or socket data formats have changed.

Stop the server, back up your test world and replace the old BowSmith JAR with `downloads/BowSmith-0.9.1.jar`. Keep just one version in the plugins folder. Restart the server. Existing socket data stays on each bow. Old BowSmith templates and gems receive English names and descriptions when they enter a player's inventory. Custom names on bows and unrelated lore are preserved. Ordinary Minecraft text follows the client's language.

### Install the visuals

In Minecraft Java Edition, open Options → Resource Packs → Open Pack Folder. Copy `BowSmith-0.9.1-Resources.zip` there without extracting it. Move it to the selected side, above any packs that override dyes, glass panes or smithing templates. Click Done and reopen the Fletching Table. Repeat on each client, or distribute the same ZIP as a server resource pack. The plugin does not host or download files.

Templates use 100% GUI scale. The pack uses a custom font for the upper panel and a client translation with a plain English fallback. The ordinary player inventory stays in its native language. Without the pack the five slots remain usable with glass markers and vanilla item models. If two packs replace the same item definitions, their selectors must be merged to keep both sets of models.

For a quick test with 30 free inventory slots run `/bow pristine`. Select the bow, insert one ordinary template, one legendary and two gems. Reopen the table to check persistence. Try a partially drawn shot and a full draw with Soul Reaper while standing normally.

BowSmith templates use a brick with the vanilla upgrade template model. This removes the diamond equipment and netherite instructions. Click a copy recipe at the crafting table to place one matching template and the ingredients. The effect ID must match, even for levelled templates. Shift-click also stages one copy. Auto-fill only takes plain ingredients to avoid spending custom gear. If the items are missing, the plugin requests a visual recipe preview with the correct template. If that optional Paper 26.x preview is unavailable, the action bar lists the ingredients. Vanilla smithing templates are unchanged.

### Server resource pack

Upload only `BowSmith-0.9.1-Resources.zip` to a direct, publicly reachable HTTPS download. Use the actual asset URL, not a release page or login screen. The server sends a link, never the ZIP itself. Avoid offering the same pack in server.properties. Use a versioned URL for each release.

The plugin appends this section to an existing config.yml if missing. Edit it under plugins/BowSmith, then run `/bow reload`. A blank URL keeps delivery inactive, even with REQUIRED. Test OPTIONAL before switching to REQUIRED.

```yaml
resource-pack:
  mode: OPTIONAL
  url: "https://raw.githubusercontent.com/AloisGurtner/BowSmith/main/downloads/BowSmith-0.9.1-Resources.zip"
  sha1: auto
  prompt: "Enable BowSmith textures for bows, crystals and the Fletching Table?"
```

- DISABLED leaves distribution to the player or another plugin.
- OPTIONAL offers the pack on join. Players can decline. Client settings control whether a prompt is shown.
- REQUIRED marks the request as mandatory. Players who reject it cannot stay connected.
- Anyone can run `/bow pack` to retry. Set Server Resource Packs to Prompt or Enabled in the multiplayer server editor. A reload affects new connections and requests.
- The pack stacks with existing server packs. Conflicting models still need merging. The finder uses an amethyst shard and the help button uses a book when the pack is absent. Geode head skins require the pack.
- The auto checksum is built into the plugin for the matching release. For repackaged or modified ZIPs set sha1 to the actual 40-character SHA-1 value. On Windows run `Get-FileHash .\BowSmith-0.9.1-Resources.zip -Algorithm SHA1`. Rebuild the pack before compiling your JAR to refresh pack.sha1.

## Broken Bow

When the last durability point of a socketed bow is used, it becomes a permanent Broken Bow in the same inventory slot. Its vanilla bow appearance is cosmetic. It cannot shoot, be mended or be repaired. The original bow, enchantments and name are lost. Empty bows break normally.

Hold the Broken Bow and open a fletching table. Click each installed template or gemstone to recover it. The table preserves XP, collected souls and gem quality. Adding upgrades is disabled. Compatible stacks take priority. If there is no space, the upgrade stays inside. You can close the table and return later. Removing the last upgrade consumes the Broken Bow and can reuse its slot even with a full inventory.

Keep the Broken Bow safe until recovery. This feature covers normal player durability loss. It does not back up items lost through death, lava, despawning or inventory deletion.

## Fletching table

Opening the menu triggers a main-hand swing. The upper centre slot previews the bow. The two bottom-left slots hold templates and the two bottom-right slots hold crystals. Diagonal arrows point to the bow. The pack hides the 21 protected filler items. Click the gray question mark at the top right with an empty cursor to open the Fletching Guide.

### Fletching Guide

Guide previews never grant crafting recipes. Collect a real non-legendary template to discover its copy recipe. Existing discoveries are preserved. Hover over icons for details and click to explore. Getting Started covers installation and removal. Bow Templates shows all 19 effects, their sources, live loot odds and levels I–V. Gemstones compares eight colors across four grades. Crafting Recipes shows all 16 template copies and 24 gem upgrades. XP & Progression, Geodes & Exploration and Broken Bows cover the remaining mechanics.

The arrow returns to the previous page, the book opens the index and the table resumes editing. The guide is read-only. If your selected bow changes while browsing, select it again. No command, book or permission is required.

- Right-click a fletching table with any item or an empty hand. A held bow is selected automatically. Otherwise click a bow in your inventory. Click the upper preview to deselect it.
- Pick up a gemstone or template and click the desired slot. Without the pack, blue panes accept templates and green panes accept gems. One item moves per insertion. The rest stays on the cursor. Shift-click selects the first available compatible slot. A multi-slot sweep is blocked.
- Click an installed item to return it to a matching stack or a free slot. With no room, it stays on the bow. Remove an item before replacing it.
- The selected bow stays in its inventory slot. Its tooltip shows templates, gem types, quality and combined nonzero modifiers. Vanilla enchantments remain visible.

## Geode Finder

Trade with a Journeyman or higher Fletcher. The additional offer costs 16 emeralds and a compass before normal price adjustments. It has three uses per restock. Existing Fletchers receive it when you interact with them. On reaching level 3, the Fletcher adds the offer in the open trading screen. Each finder lasts 128 Overworld scans including misses. The hotbar shows the three-second cooldown and durability. The tooltip shows remaining scans. Creative mode and cooldown clicks cost nothing. Old finders update on first use. Leave a free slot when using a stack of old finders.

Hold the finder in your main hand and right-click the air. In the Overworld the closest remaining BowSmith core within 128 blocks in three dimensions gives a short amethyst chime. The pitch rises as you approach. Read the arrow relative to your facing direction at the instant of the scan. A down arrow means behind you. Above or Below indicates elevation. Distance is rounded to the nearest ten blocks. Within five blocks, look around for the crystal. The scan repeats only on use, with a three-second cooldown per player. Turning after a scan does not rotate the arrow.

Only loaded chunks are checked. Plain amethyst, empty geodes and player-placed heads are ignored. A new scan can point to another crystal after mining. The pack provides the finder icon.

## Mining

In newly generated Overworld chunks, suitable amethyst geodes get two or three Crystal Cores of one colour and one white Prism Gem. Only marked nodes have special drops. The scan requires a connected shell of at least 24 amethyst blocks including three budding blocks and enough exposed surfaces. Small, broken or partially loaded geodes may differ.

Crystal Cores use standing or wall-mounted player heads. The nine skins live in the resource pack. Disable all prior packs, including the head preview. No vanilla mushroom state is reserved. Only crystals with matching chunk and skull markers grant gems. Ordinary heads retain vanilla behavior. New cores require air and spawn on top of amethyst or on a side face. Flooded geodes may have too little space. Old marked blocks become amethyst with a core above when space permits. Otherwise the core occupies the old location. Back up the world before migration. Use /bow white within 24 blocks of a loaded Prism Gem to locate it.

Mine marked nodes in Survival. Target times on dry ground at 20 TPS are 4 seconds for iron, 3 for diamond and 2.7 for netherite. A bare hand or any other tool breaks the block at its normal speed and destroys the gem. Changing tools mid-break forfeits the drop. Creative removes nodes without drops. Normal glass is unaffected. Haste, fatigue, latency and server conditions can change the timing. A temporary break speed modifier is removed after mining, interruption, tool changes or disconnect.

## Crystals and recipes

Old items in storage refresh when moved into your personal inventory. Crystals and templates now use item names so the vanilla recipe book can count them. The book estimates availability by base material and can overcount different grades, ordinary dyes or other templates. Actual crafting still validates exact crystals and the template effect.

Combine two gems of the same colour and quality with 1 Prism Gem for Cut, 4 for Polished or 7 for Pristine. Use one crafting slot per ingredient in any order. One Pristine costs 8 Raw gems and 19 Prism Gems in total.

| Gem | Frequency | Pristine benefit | Raw cost |
|---|---:|---|---|
| Blood Gem | 16% | +10% damage | −10% charge speed |
| Storm Gem | 16% | +20% arrow speed | −10% knockback |
| Pulse Gem | 16% | +25% charge speed | −10% damage |
| Zephyr Gem | 12% | +30% movement while drawing | −10% arrow speed |
| Feather Gem | 12% | 35% less gravity | −10% charge speed |
| Fracture Gem | 8% | Bypasses 20% of armor mitigation | −10% arrow speed |
| Wind Gem | 12% | 50% less air drag | −10% damage |
| Echo Gem | 8% | +25% power for supported effects | −10% movement while drawing |

Raw, Cut, Polished and Pristine grant 40%, 60%, 80% and 100% of the benefit. The corresponding penalties are 10%, 6%, 3% and 0%. Two gems of the same type are allowed. Each template must be unique.

## Template guide

Existing Mark, Frost and Hunt templates migrate to Seeker, Frostbite and Curse at level I. Piercing keeps its name. Back up your world before upgrading. Keep the existing plugin folder. Startup migration backs up the old config before changing it. The plugin recognizes stock 0.5.3 rates and earlier legendary defaults by their exact values. If an intentional custom rate matched one of those defaults, reapply it after migration. Other custom percentages, including 100% test values, remain active. Remove the percent field to use the target and rolls settings. Your bows and templates are stored on the items.

Equip two different templates, including at most one legendary. At a crafting table, put the original in the upper middle slot, the special ingredient in the centre and a diamond block in each remaining slot. Take the result with an empty cursor and one free inventory slot. Each click creates one level I copy for 63 diamonds plus the ingredient. The original keeps its XP. Use an unloaded crossbow for Piercing. Automated copying is disabled.

| Template | Source | Target | Rolls | Per roll | Copy ingredient | Use |
|---|---|---:|---:|---:|---|---|
| Tidal Wave | Ocean ruins | 24% | 1 | 24.000% | Heart Of The Sea | Push enemies away from impact. |
| Shatter | Shipwreck treasure, supply, map | 29% | 2 | 15.739% | Nautilus Shell | Scatter splinters on impact. |
| Hourglass | Desert pyramid | 38% | 4 | 11.264% | Golden Apple | Hold longer for extra damage. |
| Curse | Jungle temple | 51% | 2 | 30.000% | Totem Of Undying | Mark targets to amplify later hits. |
| Frostbite | Igloo basement | 47% | 1 | 47.000% | Blue Ice | At 100 frost, slow and hurt for 3s. |
| Piercing | Pillager outpost | 34% | 1 | 34.000% | Crossbow | Pierce enemies in a line. |
| Siege | Woodland mansion | 65% | 5 | 18.939% | Heavy Core | Disable a raised shield. |
| Ricochet | Mineshaft | 28% | 3 | 10.372% | Slime Block | Bounce off blocks. |
| Silence | Ancient city including ice boxes | 58% | 12 | 6.974% | Echo Shard | Muffle shots and evade detection. |
| Gust | Trial chests, barrels and vaults | 44% | 7 | 7.949% | Breeze Rod | Launch yourself and nearby enemies. |
| Seeker | Stronghold library, corridor, crossing | 54% | 4 | 17.645% | End Crystal | Correct aim once on release. |
| Phase | Ruined portal | 21% | 1 | 21.000% | Crying Obsidian | Shoot through thin walls. |
| Soul Harvest | Nether fortress | 46% | 4 | 14.277% | Wither Skeleton Skull | Heal on hostile kills. |
| Gilded | Bastion | 49% | 4 | 15.493% | Netherite Ingot | Gold armor boosts damage. |
| Levitation | End city | 53% | 4 | 17.201% | Shulker Shell | Lift targets into the air. |
| Heavy Impact | End ship | 62% | 2 | 38.356% | Dragon Breath | Falling arrows hit harder. |
| Sonic | Ancient city including ice boxes | 30% | 12 | 2.929% | Legendary | Pierce walls and shields after +3s. |
| Soul Reaper | Nether fortress | 32% | 4 | 9.191% | Legendary | Full draw fires all ready spirits. |
| Void Walker | End city or ship | 35% | 4 | 10.210% | Legendary | Hold +3s to pull nearby enemies in. |

Target is the chance of at least one find over a typical structure. Rolls is the assumed number of eligible containers or unlocks. Each roll is independent, with probability 1 − (1 − target/100)^(1/rolls). Actual chances depend on how many containers generate. There is no pity counter or guarantee after repeated misses. The table shows fresh defaults. Set treasure.hourglass.percent to 100 for a guaranteed Hourglass roll on the desert pyramid table. Use /bow reload after edits. Use /bow debug within 64 blocks to see the table name, actual percentage and result. Reset any test values after testing.

Only a matching loot table triggers a chest roll. Empty decorations, previously generated inventories and dispensers do not get a roll for being in a structure. Plugin-filled vanilla tables are supported. Independent legendary rolls can succeed alongside a normal template. When 27 or more stacks compete for slots, BowSmith combines compatible stacks before adding a reward. A full container or another plugin may still prevent a rolled reward from appearing. End ships are identified by nearby elytra frames or obsidian because they share the city loot table.

## How the 19 effects work

Numbers separated by slashes correspond to levels I / II / III / IV / V. Times assume 20 ticks per second. Values are before gemstone modifiers. Two HP equal one heart. The values in each template tooltip describe its current level.

Hover over the bow in your inventory to see each effect and its cumulative XP towards the next level. Level V shows MAX. Progress is always visible in the tooltip because vanilla does not expose a Shift-only conditional for item lore. The action bar shows extra charge for Hourglass, Sonic and Void Walker, plus ready Soul Reaper slots and the next recharge time. Time starts at full draw. Hourglass increases continuously. Sonic and Void Walker need a full bar. Read the cooldown before firing.

The ordinary draw takes 20 ticks regardless of gemstones. Charge Speed reduces extra wait time linearly, rounded to the nearest tick. Pulse Gem shortens the wait by 10 / 15 / 20 / 25% per gem. Blood Gem and Feather Gem extend it by 10 / 6 / 3 / 0%. The cue, action bar and release check use the same timing. Cooldowns are unaffected. The bow tooltip lists effective extra charge times.

| Extra charge | No modifier | One Pristine Pulse Gem | Two Pristine Pulse Gems |
|---|---:|---:|---:|
| Hourglass | 2 s | 1.5 s | Hold longer for extra damage. |
| Sonic or Void Walker | 3 s | 2.25 s | 1.5 s |

### Tidal Wave

Push scales with launch force. At full draw it pushes nearby targets horizontally away from the final impact, without pushing the shooter. The radius is 1.5 / 2 / 2.5 / 3 / 3.5 blocks. The horizontal velocity added is 0.3 / 0.4 / 0.5 / 0.6 / 0.7 blocks per tick before modifiers. Aim beside a target to control the direction. Bosses resist the push.

### Shatter

Wood splinters measure distance to the nearest point of each full body hitbox and hit nearby targets with line of sight to the impact. They deal 10 / 15 / 20 / 25 / 30% of the shot's estimated base damage, adjusted for shot bonuses and remaining damage. Radius is 1.5 / 2 / 2.5 / 3 / 3.5 blocks. The shooter and the final direct target are excluded. Splinters can apply Levitation or Curse when paired. They build half the normal frost and do not spawn more splinters.

### Hourglass

Hold the bow for up to two extra seconds. The damage bonus grows linearly to 10 / 15 / 20 / 25 / 30%. At level V, releasing after one extra second gives +15%. The bar shows the bonus you would get on release.

### Curse

The first hit marks the target. Subsequent damage from any source increases by 5 / 7.5 / 10 / 12.5 / 15% for 3 / 3.5 / 4 / 4.5 / 5 seconds. An equal curse refreshes the timer. A weaker curse cannot overwrite a stronger active one. The bonuses never stack. A lighter trail of particles lasts for about 80% of the curse.

### Frostbite

Full draws add 40 / 45 / 50 / 60 / 70 frost. Partial draws scale with launch force. Buildup fades after five seconds, losing two points per tick. Fire clears frost. At 100 frost, Slowness I lasts three seconds. Hits during this window do not refresh it. The three pulses at 0.6, 1.6 and 2.6 seconds each attempt 1.3125 / 1.3125 / 1.75 / 1.75 / 2.1875 HP before reductions. Wearing any leather armor piece prevents the pulses while leaving the slow intact. Direct self-hits count.

### Piercing

The arrow can pass through 1 / 1 / 2 / 2 / 3 targets. Each pass retains 40 / 60 / 60 / 80 / 80% of its remaining damage. A level V shot hits the second target for 80% and the third for 64%, before defense. A front-facing raised shield still protects its user.

### Siege

At levels I–III the first frontal shot is blocked. Land a second frontal shot on the same raised shield within three seconds to disable it and deal full damage. At IV–V the first frontal shot disables the shield and deals half damage. Shield cooldown is 2 / 2.5 / 3 / 3.5 / 4 seconds before Echo Gem. A charged Sonic takes priority and bypasses the shield.

### Ricochet

The arrow reflects off solid faces up to 1 / 1 / 2 / 2 / 3 times. Each bounce retains 50 / 70 / 70 / 85 / 85% of speed and remaining damage. If the arrow can Phase through a barrier, it passes through before considering a bounce.

### Silence

Quiets the projectile and attempts to suppress shot sounds and vibrations. A hit from outside 80 / 65 / 50 / 35 / 20% of a non-boss mob's follow range prevents that mob from targeting the shooter for three seconds. Other players can still attract it. A brief client sound may remain, and simultaneous nearby bow sounds may be interrupted.

### Gust

Adds upward velocity to the shooter and nearby targets within 1.5 / 2 / 2.5 / 3 / 3.5 blocks. The base upward impulse is approximately 0.40 / 0.49 / 0.57 / 0.63 / 0.69 blocks per tick. A direct hit adds only 36% of that impulse. Shoot the ground beside a target for full lift. Bosses resist it.

### Seeker

On release, the arrow gets one small correction toward the closest angular match among visible hostile mobs and eligible players within 96 blocks. Maximum correction is 2.72° / 3.06° / 3.40° / 3.74° / 4.08°. A short particle trail signals a correction. It does not track movement after release. Echo Gem can increase that angle by at most 20%.

### Phase

Light materials unlock by level. Level I allows leaves, II adds glass panes, III adds glass blocks, IV adds wooden fences and V adds iron bars. The light-material budget is 1 / 1 / 2 / 2 / 3 blocks per shot. Each light block retains 85% of remaining damage. From level III, one other collidable block can instead use the entire shot. This costs three layers of damage reduction, retaining 61.4% before Echo Gem. You cannot combine it with any other layer. Wooden fences and iron bars use this higher cost until their light-material tier unlocks. The arrow needs an open exit within the remaining budget. Nothing is broken.

### Soul Harvest

Finish a hostile mob with the bow to restore 1 / 1.5 / 2 / 2.5 / 3 HP, up to maximum health. Healing has a two-second cooldown per player. Test with missing health. Spawn eggs and Creative mode can trigger this effect even when the kill gives no XP.

### Gilded

Each gold armor piece worn at release adds 3 / 4.5 / 6 / 7.5 / 9% damage. A full gold set gives 12 / 18 / 24 / 30 / 36%. Switching armor after release does not change the shot.

### Levitation

Applies Levitation I for 0.6 / 0.8 / 1 / 1.2 / 1.5 seconds, then gives the target eight seconds of immunity to this template across all shooters. Further hits cannot refresh the lift during this period. Bosses are immune.

### Heavy Impact

The arrow tracks its highest sampled altitude. Each block of descent contributes one twenty-fourth of the maximum bonus, capped at 24 blocks. Maximum bonuses are 17 / 24 / 31 / 38 / 45%. At level V, 12 blocks give +22.5%. Long arcs can still lose speed. Use /bow debug to compare the measured descent and damage.

### Sonic · Legendary

Draw for three extra seconds to pierce shields and up to 2 / 3 / 4 / 5 / 6 blocks with an open exit. A charged shot deals 123.2 / 130.9 / 138.6 / 146.3 / 154% of otherwise applicable damage. The cooldown lasts 10 / 9 / 8 / 7 / 6 seconds from release, even on a miss.

### Soul Reaper · Legendary

Bow kills of living targets collect permanent souls. This includes passive mobs and players. Self-kills and armor stands are excluded. The soul count stays on the template when removed. Existing soul counters carry over. The new progression is separate from template XP.

| Permanent souls | Spirit arrows unlocked | Total arrows when ready |
|---:|---:|---:|
| 0 | 1 | 2 |
| 25 | 2 | 3 |
| 100 | 3 | 4 |
| 500 | 4 | 5 |
| 2,500 | 5 | 6 |

Draw to display the ready count on the action bar. In third person, spirits hover behind your shoulders, with a top arrow at three or five spirits. The preview uses four particles per arrow instead of seven while standing. A fully drawn shot fires the original arrow and all ready spirits, then puts ONE slot on its own timer. Partial shots leave the timers untouched. At level V, firing once a second from a full set gives 6, 5, 4, 3, 2 and 1 arrows. The first charge returns eight seconds after the first shot. Timers are shared across your bows and persist through relogs. They last 12 / 11 / 10 / 9 / 8 seconds, unaffected by Pulse Gem.

The main arrow keeps its aim. Each spirit fans out independently. The outer spirits start 0.215 blocks from center. The middle spirit deviates by 0.325–0.575 degrees, the outer ones by 1.05–1.60 degrees with up to 14 degrees of variation around their outward axis. Speed and damage are unchanged. Count only ready spirits. One is centered, two add the upper point, three make a chevron, four form a cross without its lower point, and five complete the cross. The regular arrow also fires through the middle. Near obstacles, launch positions move inward to avoid spawning through walls. Sneak while drawing to show extra outlines behind the camera. Sneaking is optional. They cost no extra ammunition and cannot be picked up. Their damage multiplier is 20% each, rising by one percentage point per doubling of the permanent count above 2,500. A spirit does not copy special ammunition or critical hits. The second template can bounce, pierce or trigger impact effects. Push, frost buildup, curse strength, shield cooldown and levitation duration on spirits have a 40% multiplier. Shatter scales with spirit damage. Normal hit immunity still applies, so several arrows arriving together may not deal their combined damage.

### Void Walker · Legendary

Draw for three extra seconds. A charged shot can cross 1 / 1 / 2 / 2 / 3 blocks of vertical wall with an open exit. Aim at the floor to anchor a vortex. Only the arrow creating the vortex is removed. Other arrows fly normally. Radius is 3 / 3.5 / 4 / 4.5 / 5 blocks and duration is 1.5 / 1.75 / 2 / 2.25 / 2.5 seconds. The shooter and bosses resist the pull. The cooldown starts at release and lasts four seconds.

## Combat and XP

Both templates earn the full reward. Total XP thresholds are 0, 500, 2,000, 4,500 and 8,000. Removed templates retain progress and stored souls. Keep the bow in your inventory with the original templates installed until impact and boss death. Switching to another bow does not redirect rewards.

| Target | XP per HP dealt | Kill XP | Minimum HP for participation |
|---|---:|---:|---:|
| Passive mob | 0.1 | 0 | — |
| Typical hostile | 0.5 | 3 | — |
| Silverfish, endermite, tiny slime | 0.3 | 1 | — |
| Creeper, blaze, pillager | 0.75 | 5 | — |
| Guardian, shulker, witch | 1 | 10 | — |
| Piglin brute, evoker, ravager | 1.5 | 20 | — |
| Elder guardian | 2 | 50 | — |
| Warden | 0.1 | 10 | 100 |
| Wither | 2.5 | 150 | 50 |
| Ender dragon | 2.5 | 250 | 40 |

Survival only. Overkill is excluded. Ordinary kills need a finishing hit. Boss contributions are tracked in memory per player and boss. The player must be online at death. Warden damage credit stops at 500 HP. No XP from PvP, villagers, tamed pets, breeding, eggs or command spawns. Regular spawners give at most 25%. The local multiplier is the smaller of 100% and 20 divided by the current kill number within 16 blocks over the previous five minutes. The stricter of the source and local limit applies. A separate player-wide budget for non-boss XP starts at 390 and refills at 65 XP per minute. Souls have their own budget starting at 30, refilling by one every ten seconds. These balances survive relogs, refill during breaks and cannot exceed their initial capacities. A kill with an empty soul budget can still grant XP.

### Farm estimates

Simulated from zero with full initial budgets at 20 TPS, zombie kills at one location, all remaining HP dealt by the bow, no healing or downtime. Times are rounded. Each row assumes continuous use of an intact or repaired bow.

| Kills/min | Natural 20 HP to V | Spawner 20 HP to V | Spawner 1 HP to V | 2,500 souls |
|---:|---:|---:|---:|---:|
| 5 | 2h 33m | 8h 12m | 30h 28m | 8h 20m |
| 10 | 2h 29m | 4h 06m | 15h 14m | 6h 52m |
| 20 | 2h 26m | 2h 33m | 9h 30m | 6h 52m |
| 60 | 2h 25m | 2h 27m | 9h 25m | 6h 52m |

At high throughput a full-health zombie gives 13 raw XP, while a one-HP finisher gives only 3.5. Across many hours the local cap corresponds to four full-value kills per minute.

- The strength gap between effects still needs multiplayer testing. Check region protection compatibility on a test server before enabling area effects.

## Operator commands

Use `/bowsmith` or `/bow` with permission `bowsmith.debug`.

- `survival` gives enchanted netherite gear, Speed Boots (+60% base movement speed while worn), elytra, 128 rockets, tools, shield, bow, arrows and supplies. Empty armor and offhand slots are filled automatically. Leave 17 inventory slots free plus one for each occupied equipment slot. No mode or rule changes.
- `rules` requires minecraft.command.gamerule in addition to bowsmith.debug. It prints previous and current settings, enables keep_inventory and sets players_sleeping_percentage to 0 for one-player sleep. This affects other players too. Restore prior values with /gamerule if needed.
- `finder` gives a Geode Finder for testing.
- `templates` gives all 19 templates. `template soul_reaper 3` gives one at level III. `max` raises installed templates to V. On a test bow, use /bow spirits to permanently raise an equipped Soul Reaper to at least 2,500 souls.
- `kit` gives a small starter set. `raw` (or `all`), `cut`, `polished` and `pristine` give full test sets requiring 30 free slots. The old aliases `fine`, `flawless` and `perfect` still work.
- `inspect` shows the four slots on the held bow. `debug` toggles shot data.
- `white` locates the nearest marked white node within 24 blocks of the player in loaded chunks.
- `reload` reads template settings from config.yml.

## In-game checks

1. Open a table empty-handed. Select a renamed enchanted bow. Place a Raw Blood Gem in the rightmost crystal slot, then shift-click another Raw Blood Gem. Look for +8% Damage and -20% Charge Speed.
2. Remove both gems and verify the original bow name, enchantments and stack counts. Close the menu while holding a partial stack. Check that the total stays the same.
3. Break separate crystals by hand, with a stone pickaxe and with each supported pickaxe. The first two should disappear without any drops. Each supported pickaxe should yield one gem. Stop midway and mine ordinary glass immediately. Check that normal mining speed returns.
4. Rejoin with a bow from 0.3.1 and inspect the English tooltip. Test a new recipe with older gems after inventory migration.

5. Test a levelled copy, a wrong ingredient and a full inventory. Confirm that only a valid copy consumes materials.
6. Hit naturally spawned mobs in Survival. Check both XP bars after switching bows and reconnecting. Finish a Wither in melee after contributing 50 HP with arrows.
7. Test Phase and Ricochet against thin barriers, Siege against raised shields and Levitation against repeated hits. Compare charged shots with and without gems.

8. In Creative, use a zombie egg and a Soul Reaper bow. Check the soul counter. Release a partial shot, then fully draw while standing to fire a volley and confirm the collection remains unchanged. Repeat in Survival with missing health and Soul Harvest. Check 0 XP for egg mobs.
9. Pair Hourglass and Void Walker. Verify two independent bars and consecutive fully charged vortex impacts. Compare level V Sonic to regular shots outside cooldown.
10. Check migrated and freshly issued templates with normal tooltips. Verify the XP bar, item model and lack of vanilla smithing instructions.

11. Test a torch in the off hand at the fletching table. Compare normal draw on a plain bow and one with two Pristine Pulse Gems. Test Sonic one tick before and at the full charge cue. Try a direct shield hit from both sides with a friend.
12. Enable /bow debug and compare newly generated stronghold, mansion, ancient city, jungle temple and trial chamber loot at 100% and 0%. Restore normal rates afterwards.

13. With Sonic V and no crystals, wait for Ready before releasing. Compare six and seven adjacent stone blocks with an open exit after the wall. Wait six seconds between shots.
14. With Phase III, compare one stone block and two glass blocks. Then try three leaf blocks with Phase V. Check remaining damage without a second template.
15. Fire a separate arrow across an active vortex. Test both a player and a skeleton. While drawing a Soul Reaper bow with 2,500 souls, compare the standing and crouched previews and fire consecutive full draws.

16. Enable only the 0.9.1 BowSmith pack. Open the Fletching Table. Check the grey background and diagonal arrows at two GUI scales.
17. Use two Raw Blood Gems and one Prism Gem. Check that the Cut Blood Gem appears with the craftable filter enabled. Repeat with ordinary dye and verify no gem can be produced.
18. Put a brick, an ordinary smithing template and several BowSmith templates before Soul Harvest in inventory. Select Soul Harvest with and without seven diamond blocks and a wither skeleton skull. Check the preview and verify the original retains its XP after copying.
19. Shift-click a placeholder and immediately press E. Reopen inventory and verify no menu icons remain. Repeat with a socketed bow and verify each extracted item is returned once.
20. Click Orange Dye with just Blood and Zephyr Gems in both inventory crafting and a workbench. Check that the gems stay put. Add red and yellow dyes, then test normal and shift-click placement.

21. Compare Soul Reaper first and third person while walking, looking up and sneaking. Compare the volley with Shatter and with Ricochet. Stand near the impact for spatial cues.
22. Check a single Tidal Wave impact with the new pack. Listen for a delayed repeat. Compare Silence + Shatter to ordinary Shatter with a second player.
23. Compare Siege I and IV on a second player's raised shield. Try a fully charged Sonic on the same target.

24. Hover over an upgraded bow. Verify XP for both templates and MAX at level V. Check that sneaking no longer shows XP. Check the original aim against a wall at 30 blocks, then fire a full Soul Reaper volley.
25. Compare an old gem geode and a new one. Check one white and two or three matching coloured blocks. Reload the chunk and check each visible face for break cracks. Mine the blocks and verify one gem per node. Confirm ordinary player glass is untouched.

## Sound guide

Sound volume inputs have been raised by 50% across BowSmith. Minecraft can cap loudness or increase audible range at higher values. Vanilla arrow sound settings are unchanged. Use the Players volume slider. The new pack registers one BowSmith event that references the vanilla single splash. Without it Tidal Wave can be inaudible. All other sounds use vanilla events directly. Pitch affects playback speed as well as tone. Mix ratios describe volume settings, so perceived balance will vary.

| Effect | Cue |
|---|---|
| Soul Reaper | Soul escape on collection, a low amethyst chime on recharge while holding the bow and one fast Vex charge per volley. |
| Void Walker | Private heartbeat when ready, deep conduit at the vortex and a short beacon on collapse. |
| Sonic | Accelerated Warden charge after normal draw, anchor when ready and a deep boom on release. The charge starts at the beginning of the vanilla sample. |
| Tidal Wave | One splash with volume proportional to draw strength. |
| Shatter | Wooden door and bamboo break, mixed 65/35 once per volley. |
| Hourglass | Accelerating lever and hi-hat ticks, followed by a bell. |
| Curse | High Enderman scream on first application. Refreshes stay quiet. |
| Frostbite | A short freeze hit changes to a lower sound on reaching 100 frost. |
| Piercing | Trident and sweep rise in pitch on successive penetrations. |
| Siege | Low shield block on the first guard and item break when disabled. |
| Ricochet | Anvil and chain rise with each bounce. |
| Silence | Suppresses BowSmith combat sounds. Private ready and level-up cues remain. Vanilla suppression has the limits described above. |
| Gust | Wind charge and Breeze, mixed 70/30 with a higher pitch on self-launch. |
| Seeker | Private crossbow latch and pling on target correction. |
| Phase | Vex on entry, Enderman on exit for each continuous wall. |
| Soul Harvest | Soul escape on the victim, then a private chime three ticks later on actual healing. |
| Gilded | Gold armor and bell, mixed 20/80. The bell rises with equipped pieces. |
| Levitation | Shulker hit and three ascending flute notes two ticks apart on successful lift. |
| Heavy Impact | Arrow from four blocks, deepslate from ten, critical hit from eighteen, wood replaces the critical hit at twenty-four. |

Opening and closing the table, crafting, copying and discovering loot stay quiet. Manually selecting a bow plays wood and button sounds. Templates use chain, gems use bell. Removing the last item from a broken bow adds no extra cue. Level II–IV use ascending level-up pitches, V uses the challenge toast. Simultaneous upgrades in one reward play the highest cue once.


## Build and verification

The pack source is in pack/. To regenerate the ZIP from the original artwork, run `node build-pack.cjs` with ImageMagick convert and zip available. The included generated assets support running the Maven tests without rebuilding the pack.

Open pom.xml in IntelliJ with JDK 25 and run Maven package. The resulting JAR is in target. The build was compiled against Paper APIs 26.1.2 and 26.4.1. The tests cover 344,064 ordered socket layouts and a MockBukkit startup with 40 recipes, copy validation and item persistence. A live Minecraft client test is still needed. Some Paper API methods used by the plugin are deprecated.
