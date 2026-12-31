# BowSmith 0.13.0

Existing servers keep their saved rates. To use the new legendary defaults, set treasure.sonic.target to 37, treasure.soul_reaper.target to 38 and treasure.void_walker.target to 39. Keep rolls at 12, 4 and 4 respectively. Direct percent overrides take priority.

A server-side Paper plugin for Java 25. No client mod is needed. Enable the matching resource pack to see the artwork.

## Update

Stop the server, back up your world and replace the old BowSmith JAR with `downloads/BowSmith-0.13.0.jar`. Keep your existing `config.yml`. Use automatic delivery or install the matching ZIP manually. Remove older local BowSmith packs to prevent conflicts. Restart with only one BowSmith JAR installed. Existing socket data stays on each bow. Old templates and gems receive English names and descriptions when they enter a player's inventory. Marked glass, stem and amethyst nodes convert to player heads on chunk load. The server caches loot probabilities at startup and refreshes them on `/bow reload`.

### Changes in 0.13.0

A Geode Finder is now a glinting clock without the resource pack. The matching pack shows the crystal dial. The scan radius, cooldown and number of uses stay the same. Marked recovery compasses migrate with the remaining scans intact. Old stacked finders separate on use if there is space. Ordinary clocks and recovery compasses stay unchanged.

The official download is tied to a specific Git commit. The plugin upgrades the stock 0.9.1 main and v0.9.1 links when the checksum is set to auto. Custom URLs, explicit hashes and the selected mode stay intact.

### Server controls

Only an operator can use `/bow admin`. The plugin checks operator status again on every menu interaction. Left-click to change a setting. Server settings persist in config.yml. The debug button is personal and session-only.

- Templates controls individual effects on future shots and new loot. Installed items and XP stay intact. The catalogue still shows disabled items.
- Creative Catalogue grants real items to operators in any game mode. Left-click to receive one. Right-click a template to cycle I–V. Use the diamond to cycle the four crystal grades. Keep a slot free.
- Sound library lets you mute individual BowSmith cues. Right-click previews one sound privately at normal pitch. Global volume and separate personal and world controls apply to gameplay.
- Structure loot controls new template drops, including vaults. Crystal generation affects newly generated chunks only. Fortune affects future crystal harvests.
- Upgraded bow PvP controls hits against other players. Team hits controls direct shots at teammates within server rules. Area effects retain teammate protection. The farm limiter controls repeated kills and the XP and soul budgets. XP can be paused separately.
- Right-click Resource pack to cycle modes for future joins. REQUIRED can prevent players who decline the pack from joining. This does not change the hosted URL or checksum.

### Optional skeleton upgrades

Off by default. Only naturally spawning ordinary skeletons receive a roll. The distribution is 80% normal, 10% one crystal, 6% one effect, 3% one of each, 0.9% two effects and 0.1% two of each. Disabled effects leave fewer choices. Switching the setting off also suspends upgrades on existing skeletons.

The first pool uses Curse, Levitation, Ricochet, Phase and Heavy Impact up to level III, plus Blood, Storm, Feather, Fracture and Wind gems up to Polished. No player progression is awarded to the skeleton. Modifiers belong to the mob. Equipment, enchantments, drop probability and loot tables are left untouched. Vanilla can still change durability on drop.

### Live checks

Try /bow admin as an operator and a normal player. Check settings after a restart. Copy a level V template and try the old pattern. With skeleton upgrades enabled, inspect natural skeletons and their dropped bows. Check PvP and team protection with a second player.

### Verification

Run `mvn clean package` with JDK 25 and `node check-pack.cjs`. The draw test counts 20 decodes and 760 display refreshes in 4,000 simulated draw ticks across 20 unchanged bows with Hourglass and Soul Reaper. A radius-128 search from the origin with no target checks 224 of 289 candidate chunks. These are operation counts. Live performance depends on server load.

On a test server, check a fast shift-click followed by close, disconnect during a drag, and recovery of a previously upgraded bow. Try a hopper-fed Crafter with a template copy recipe and a normal gem recipe. The copy should be blocked and valid gem upgrades should still work. Check spirit trails with multiple archers. Monitor tick times and heap use during sustained combat and after players leave.

### Install the visuals

In Minecraft Java Edition, open Options → Resource Packs → Open Pack Folder. Copy `BowSmith-0.13.0-Resources.zip` there without extracting it. Move it to the selected side, above any packs that override dyes, glass panes or smithing templates. Click Done and reopen the Fletching Table. Repeat on each client, or distribute the same ZIP as a server resource pack. The plugin does not host or download files.

Templates use 100% GUI scale. The pack uses a custom font for the upper panel and a client translation with a plain English fallback. The ordinary player inventory stays in its native language. Without the pack the five slots remain usable with glass markers and vanilla item models. If two packs replace the same item definitions, their selectors must be merged to keep both sets of models.

For a quick test with 30 free inventory slots run `/bow pristine`. Select the bow, insert one ordinary template, one legendary and two gems. Reopen the table to check persistence. Try a partially drawn shot and a full draw with Soul Reaper while standing normally.

BowSmith templates use a brick with the vanilla upgrade template model. This removes the diamond equipment and netherite instructions. Click a copy recipe at the crafting table to place one matching template and the ingredients. The effect ID must match, even for levelled templates. Shift-click also stages one copy. Auto-fill only takes plain ingredients to avoid spending custom gear. If the items are missing, the plugin requests a visual recipe preview with the correct template. If that optional Paper 26.x preview is unavailable, the action bar lists the ingredients. Vanilla smithing templates are unchanged.

### Server resource pack

Automatic delivery defaults to OPTIONAL. Keep the official URL and auto checksum together. Use DISABLED for manual installation. Avoid offering the same pack in server.properties. Use /bow reload after edits.

```yaml
resource-pack:
  mode: OPTIONAL
  url: "https://raw.githubusercontent.com/AloisGurtner/BowSmith/ca23bd836e0fdd8b1bb1606b89a669ddd9f02178/downloads/BowSmith-0.13.0-Resources.zip"
  sha1: auto
  prompt: "Enable BowSmith textures for bows, crystals and the Fletching Table?"
```

- DISABLED leaves distribution to the player or another plugin.
- OPTIONAL offers the pack on join. Players can decline. Client settings control whether a prompt is shown.
- REQUIRED marks the request as mandatory. Players who reject it cannot stay connected.
- Anyone can run `/bow pack` to retry. Set Server Resource Packs to Prompt or Enabled in the multiplayer server editor. A reload affects new connections and requests.
- The pack stacks with existing server packs. Conflicting models still need merging. The finder uses a glinting clock and the help button uses a book when the pack is absent. Geode head skins require the pack.
- The auto checksum is built into the plugin for the matching release. For repackaged or modified ZIPs set sha1 to the actual 40-character SHA-1 value. On Windows run `Get-FileHash .\BowSmith-0.13.0-Resources.zip -Algorithm SHA1`. The pack generator writes a SHA-1 file under dist. The published hash in src/main/resources/pack.sha1 stays pinned to the official ZIP.

## Broken Bow

When the last durability point of a socketed bow is used, it becomes a permanent Broken Bow in the same inventory slot. The broken bow model is cosmetic. It cannot shoot, be mended or be repaired. The original bow, enchantments and name are lost. Empty bows break normally.

Hold the Broken Bow and open a fletching table. Click each installed template or gemstone to recover it. The table preserves XP, collected souls and gem quality. Adding upgrades is disabled. Compatible stacks take priority. If there is no space, the upgrade stays inside. You can close the table and return later. Removing the last upgrade consumes the Broken Bow and can reuse its slot even with a full inventory.

Keep the Broken Bow safe until recovery. This feature covers normal player durability loss. It does not back up items lost through death, lava, despawning or inventory deletion.

## Fletching table

Opening the menu triggers a main-hand swing. The upper centre slot previews the bow. The two bottom-left slots hold templates and the two bottom-right slots hold crystals. Diagonal arrows point to the bow. The pack hides the 21 protected filler items. Click the gray question mark at the top right with an empty cursor to open the Fletching Guide.

### Fletching Guide

Guide previews never grant crafting recipes. Collect a real non-legendary template to discover its copy recipe. Existing discoveries are preserved. Hover over icons for details and click to explore. Getting Started covers installation and removal. Bow Templates shows all 22 effects, their sources, live loot odds and levels I–V. Gemstones compares eight colors across four grades. Crafting Recipes shows all 19 template copies and 24 gem upgrades. XP & Progression, Geodes & Exploration and Broken Bows cover the remaining mechanics.

The arrow returns to the previous page, the book opens the index and the table resumes editing. The guide is read-only. If your selected bow changes while browsing, select it again. No command, book or permission is required.

- Right-click a fletching table while standing to open it. Sneak to use the held item normally, including wind charges and blocks. A held bow is selected automatically. Otherwise click a bow in your inventory. Click the upper preview to deselect it.
- Pick up a gemstone or template and click the desired slot. Without the pack, blue panes accept templates and green panes accept gems. One item moves per insertion. The rest stays on the cursor. Shift-click selects the first available compatible slot. A multi-slot sweep is blocked.
- Click an installed item to return it to a matching stack or a free slot. With no room, it stays on the bow. Remove an item before replacing it.
- The selected bow stays in its inventory slot. Its tooltip shows templates, gem types, quality and combined nonzero modifiers. Vanilla enchantments remain visible.

## Geode Finder

Trade with a Journeyman or higher Fletcher. The additional offer costs 16 emeralds and a compass before normal price adjustments. It has three uses per restock. Existing Fletchers receive it when you interact with them. On reaching level 3, the Fletcher adds the offer in the open trading screen. Each finder lasts 128 Overworld scans including misses. The hotbar shows the three-second cooldown and durability. The tooltip shows remaining scans. Creative mode and cooldown clicks cost nothing. Old finders update on first use. Leave a free slot when using a stack of old finders.

Hold the finder in your main hand and right-click the air. In the Overworld the closest remaining BowSmith core within 128 blocks in three dimensions gives a short amethyst chime. The pitch rises as you approach. Read the arrow relative to your facing direction at the instant of the scan. A down arrow means behind you. Above or Below indicates elevation. Distance is rounded to the nearest ten blocks. Within five blocks, look around for the crystal. The scan repeats only on use, with a three-second cooldown per player. Turning after a scan does not rotate the arrow.

Only loaded chunks are checked. Plain amethyst, empty geodes and player-placed heads are ignored. A new scan can point to another crystal after mining. The pack provides the finder icon.

## Mining

In newly generated Overworld chunks, suitable amethyst geodes get two or three Crystal Cores of one colour and one white Prism Gem. Only marked nodes have special drops. The scan requires a connected shell of at least 24 amethyst blocks including three budding blocks and enough exposed surfaces. Small, broken or partially loaded geodes may differ.

Crystal Cores use standing or wall-mounted player heads. The nine floor skins and nine wall skins live in the resource pack. Disable all prior packs, including the head preview. No vanilla mushroom state is reserved. Only crystals with matching chunk and skull markers grant gems. Ordinary heads retain vanilla behavior. New cores require air and spawn on top of amethyst or on a side face. Flooded geodes may have too little space. Old marked blocks become amethyst with a core above when space permits. Otherwise a head can occupy the old location if support is available. Back up the world before migration. Use /bow white within 24 blocks of a loaded Prism Gem to locate it.

Mine marked nodes in Survival. Fortune applies to both coloured and white cores. Each core independently drops 1 gem without Fortune, 1–2 at I, 1–3 at II and 1–4 at III. Fortune III gives 1 gem 40% of the time and 2, 3 or 4 gems 20% each. Silk Touch always gives one gem with a qualifying pickaxe, including on tools with both enchantments. The core itself never drops as a wearable head.

Target times on dry ground at 20 TPS are 4 seconds for iron, 3 for diamond and 2.7 for netherite. A bare hand or any other tool breaks the block at its normal speed and destroys the gem. Changing tools mid-break forfeits the drop. Creative removes nodes without drops. Normal glass is unaffected. Haste, fatigue, latency and server conditions can change the timing. A temporary break speed modifier is removed after mining, interruption, tool changes or disconnect.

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
| Fracture Gem | 8% | Bypasses 10% of armor mitigation | −10% arrow speed |
| Wind Gem | 12% | 50% less air drag and up to +5% ranged damage | −10% damage |
| Echo Gem | 8% | +25% power for supported effects | −10% movement while drawing |

Raw, Cut, Polished and Pristine grant 40%, 60%, 80% and 100% of the benefit. The corresponding penalties are 10%, 6%, 3% and 0%. Two gems of the same type are allowed. Each template must be unique.

Wind adds 2 / 3 / 4 / 5 percentage points to direct arrow damage per gem at maximum distance. The bonus increases linearly from zero at 20 blocks to full strength at 60 blocks. It uses horizontal displacement from launch to target. Bounces do not add path length. Two Pristine gems cap at +10%. Raw, Cut and Polished still have their ordinary damage penalty.

## Advancements

Open a Fletching Table in Survival. The 17 entries use native criteria under bowsmith:progress/. Branches are independent. Collection progress counts distinct item types, regardless of level or grade. The recipe book and guide previews do not count. The server checks real inventory slots on join and when an item enters the inventory. Items previously consumed or lost cannot be reconstructed. This tree uses new IDs and does not import the 0.9.4 prototype. Players earn vanilla experience points for challenges, separately from template XP. Vanilla chat announcements and toasts are enabled. The server advancement announcement rule still applies. The four horizontal paths only affect layout. You can earn a later advancement before its parent.

Existing fully socketed bows count toward Bow Up and Bow Before Me when selected at the table or fired. String Theory still requires inserting a gem or template. The Art of War requires earning the final level yourself.

| Title | Requirement | XP |
|---|---|---:|
| BowSmith | Open a Fletching Table. | — |
| Diamonds Aren't Forever | Successfully mine a Crystal Core. | — |
| Rough Around the Edges | Craft a Cut Gem. | — |
| The Crown Jewel | Craft a Pristine Gem. | — |
| True Colors | Collect all eight gem types. Prism is excluded. | 50 |
| A Sixth Sense | Detect a core with the Geode Finder. | — |
| An Ancient Art | Obtain a template. | — |
| Worth Every Diamond | Successfully duplicate a template. | — |
| The Art of War | Earn the final XP for level V yourself. | — |
| Legends Never Die | Obtain a legendary template. | — |
| The Lost Archives | Collect the 19 original templates. | 100 |
| String Theory | Insert a template or gem at the table. | — |
| Bow Up | Fill all four sockets. | — |
| A Ghastly Distance | Kill a ghast with an upgraded bow from at least 60 horizontal blocks away. | 50 |
| Around the Corner | Hit a mob out of sight with Shatter splinters. | — |
| Bow Before Me | Equip two level V templates and two Pristine gems on one bow. | 100 |
| Hidden challenge | Discover the final secret after Bow Before Me. | 100 |

Restart Paper after replacing the JAR. Check the console for advancement registration warnings. Check the tab after opening the table in Survival and after rejoining. No additional resource pack changes are needed.

## Template guide

Existing Mark, Frost and Hunt templates migrate to Seeker, Frostbite and Curse at level I. Piercing keeps its name. Back up your world before upgrading. Keep the existing plugin folder. Startup migration backs up the old config before changing it. The plugin recognizes stock 0.5.3 rates and earlier legendary defaults by their exact values. If an intentional custom rate matched one of those defaults, reapply it after migration. Other custom percentages, including 100% test values, remain active. Remove the percent field to use the target and rolls settings. Your bows and templates are stored on the items.

Equip two different templates, including at most one legendary. At a crafting table, put the original in the upper middle slot, the special ingredient in the centre three diamond blocks along the bottom and individual diamonds in the other four slots. Take the result with an empty cursor and one free inventory slot. Each click creates one level I copy for 31 diamonds plus the ingredient. The original keeps its XP. Use an unloaded crossbow for Piercing. Automated copying is disabled.

| Template | Source | Target | Rolls | Per roll | Copy ingredient | Use |
|---|---|---:|---:|---:|---|---|
| Hook | Enchanted book caught by fishing | 50% | 1 | 50.000% | Plain fishing rod | Pull the target closer. |
| Signal Fire | Abandoned Camp | 36% | 3 | 13.823% | Soul Campfire | Burn and reveal targets. |
| Ironclad | Village | 32% | 4 | 9.191% | Iron Block | Brace while drawing and launch on impact. |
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
| Sonic | Ancient city including ice boxes | 37% | 12 | 3.777% | Legendary | Pierce walls and shields after +3s. |
| Soul Reaper | Nether fortress | 38% | 4 | 11.264% | Legendary | Full draw fires all ready spirits. |
| Void Walker | End city or ship | 39% | 4 | 11.624% | Legendary | Hold +3s to pull nearby enemies in. |

Target is the chance of at least one find over a typical structure. Rolls is the assumed number of eligible containers or unlocks. Each roll is independent, with probability 1 − (1 − target/100)^(1/rolls). Actual chances depend on how many containers generate. There is no pity counter or guarantee after repeated misses. The table shows fresh defaults. Set treasure.hourglass.percent to 100 for a guaranteed Hourglass roll on the desert pyramid table. Use /bow reload after edits. Use /bow debug within 64 blocks to see the table name, actual percentage and result. Reset any test values after testing.

Only a matching loot table triggers a chest roll. Empty decorations, previously generated inventories and dispensers do not get a roll for being in a structure. Plugin-filled vanilla tables are supported. Independent legendary rolls can succeed alongside a normal template. When 27 or more stacks compete for slots, BowSmith combines compatible stacks before adding a reward. A full container or another plugin may still prevent a rolled reward from appearing. End ships are identified by nearby elytra frames or obsidian because they share the city loot table.

## How the 22 effects work

### Hook

Fishing up an enchanted book can give a bonus template at the angler's feet. The book stays intact. The fishing switch in the admin menu works independently of structure loot. Direct hits pull horizontally with strengths of 0.2, 0.3, 0.4, 0.5 and 0.6 at full draw. Partial draw scales the pull. Bosses and targets within one horizontal block are exempt. Use a fresh, unmodified fishing rod to copy Hook.

### Signal Fire

Common and secret camp chests and camp barrels roll independently. Natural camp loot requires Minecraft 26.3 or later. A main arrow creates a stationary zone at final impact for 1, 1.5, 2, 2.5 or 3 seconds. Radius grows from 1.5 to 2.5 blocks in quarter-block steps. Exposed enemies glow in the zone and for 1.5 seconds after leaving. Overlapping zones share a limit of 1 HP of fire damage per target per second before mitigation. Water or Fire Resistance prevents damage. No blocks change. Ghost arrows do not spawn extra zones.

### Ironclad

Village chests can contain Ironclad. Melee and projectile damage reduction rises to 8, 11, 13, 15 or 16 percent. Knockback reduction rises to 50, 70, 85, 95 or 100 percent. Both scale continuously from the start of the draw to full charge and end on release. Hold for two extra seconds after the normal draw, shortened by Pulse gems, to launch a target on a direct hit. The target has a four-second launch cooldown. Gust and Ironclad share one vertical impulse on that hit. No bonus damage or armor bypass.

For live testing, walk out of a zone, try two overlapping zones, test Hook at different draw strengths and compare a charged Ironclad shot with and without Gust. Check damage and knockback during draw and immediately after release.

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

When Gust or Tidal Wave is paired with Soul Reaper, each target receives at most 115% of the strongest individual push from that volley. Main and spirit arrows share this limit, even across separate ticks. The limit also applies to self-launches with Gust. Separate shots have separate limits.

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

Fully charged Sonic also checks the travelled path up to 0.625 blocks outside a target’s body. A graze deals 80% of noncritical arrow damage with the Sonic multiplier applied once. A direct hit keeps normal critical rolls. An arrow cannot deal both hits to the same target. Piercing retains its own target limit. At level V a base hit of 6 HP yields 9.24 HP directly or 7.392 HP on a graze before mitigation and other bonuses.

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

Survival only. Overkill is excluded. Ordinary kills need a finishing hit. Boss contributions are tracked in memory per player and boss. The player must be online at death. Warden damage credit stops at 500 HP. No XP from PvP, villagers, tamed pets, breeding, eggs or command spawns. Regular spawners give at most 25%. The local multiplier is the smaller of 100% and 50 divided by the current kill number within 16 blocks over the previous five minutes. The stricter of the source and local limit applies. A separate player-wide budget for non-boss XP starts at 390 and refills at 130 XP per minute. Souls have their own budget starting at 30, refilling by one every ten seconds. These balances survive relogs, refill during breaks and cannot exceed their initial capacities. A kill with an empty soul budget can still grant XP.

### Farm estimates

Simulated from zero with full initial budgets at 20 TPS, zombie kills at one location, all remaining HP dealt by the bow, no healing or downtime. Times are rounded. Each row assumes continuous use of an intact or repaired bow.

| Kills/min | Natural 20 HP to V | Spawner 20 HP to V | Spawner 1 HP to V | 2,500 souls |
|---:|---:|---:|---:|---:|
| 5 | 2h 03m | 8h 12m | 30h 28m | 8h 20m |
| 10 | 1h 02m | 4h 06m | 15h 14m | 6h 52m |
| 20 | 0h 59m | 2h 03m | 7h 37m | 6h 52m |
| 60 | 0h 59m | 1h 00m | 3h 47m | 6h 52m |

At high throughput a full-health zombie gives 13 raw XP, while a one-HP finisher gives only 3.5. Across many hours the local cap corresponds to ten full-value zombie kills per minute.

- The strength gap between effects still needs multiplayer testing. Check region protection compatibility on a test server before enabling area effects.

## Operator commands

Use `/bowsmith` or `/bow` with permission `bowsmith.debug`.

- `survival` gives enchanted netherite gear, Speed Boots (+60% base movement speed while worn), elytra, 128 rockets, tools, shield, bow, arrows and supplies. Empty armor and offhand slots are filled automatically. Leave 17 inventory slots free plus one for each occupied equipment slot. No mode or rule changes.
- `rules` requires minecraft.command.gamerule in addition to bowsmith.debug. It prints previous and current settings, enables keep_inventory and sets players_sleeping_percentage to 0 for one-player sleep. This affects other players too. Restore prior values with /gamerule if needed.
- `finder` gives a Geode Finder for testing.
- `templates` gives all 22 templates. `template soul_reaper 3` gives one at level III. `max` raises installed templates to V. On a test bow, use /bow spirits to permanently raise an equipped Soul Reaper to at least 2,500 souls.
- `kit` gives a small starter set. `raw` (or `all`), `cut`, `polished` and `pristine` give full test sets requiring 30 free slots. The old aliases `fine`, `flawless` and `perfect` still work.
- `inspect` shows the four slots on the held bow. `debug` toggles shot data.
- `white` locates the nearest marked white node within 24 blocks of the player in loaded chunks.
- `reload` reads template settings from config.yml.

## In-game checks

After a full restart, open the table in Survival with a fresh player. Confirm the toast and one vanilla chat announcement. Check that the progress of a returning player is intact. Try a wind charge in each hand while sneaking at the table, then release sneak and verify the table opens without consuming the item.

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

16. Enable only the 0.13.0 BowSmith pack. Open the Fletching Table. Check the grey background and diagonal arrows at two GUI scales.
17. Use two Raw Blood Gems and one Prism Gem. Check that the Cut Blood Gem appears with the craftable filter enabled. Repeat with ordinary dye and verify no gem can be produced.
18. Put a brick, an ordinary smithing template and several BowSmith templates before Soul Harvest in inventory. Select Soul Harvest with and without three diamond blocks, four diamonds and a wither skeleton skull. Check the preview and verify the original retains its XP after copying.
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
