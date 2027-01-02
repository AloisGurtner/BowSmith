# BowSmith 0.20.0 compatibility

The beta was compiled on JDK 25 against Paper 26.1.2. All 221 automated tests passed. A previous standalone 26.1.2 packet serialization check verified recipe availability changes with no recipe notifications. Live client refresh and other Paper versions still need verification. The display adapter falls back to vanilla estimates if incompatible.

## Historical 0.16.1 checks

The distributed JAR was built on Java 25 with Paper API 26.1.2. The production sources also compiled against each API below. The same distributed JAR resolved 867 distinct public member references in the Bukkit, Paper, legacy Paper and Adventure namespaces on each test classpath. These are source and linkage checks, not six server boots.

| Paper API | Adventure API | Resource format | Compile | Unresolved members |
|---|---|---|---|---:|
|26.1.1.build.29-alpha|4.26.1|84.0|Pass|0|
|26.1.2.build.74-stable|4.26.1|84.0|Pass|0|
|26.2.build.135-stable|5.2.0|88.0|Pass|0|
|26.3.build.278-stable|5.2.0|97.1|Pass|0|
|26.4.build.71-alpha|5.2.0|104.0|Pass|0|
|26.4.1.build.94-beta|5.2.0|104.0|Pass|0|

For the linkage check compile tools/Check.java on Java 25. Run Check with the plugin JAR path as its argument and tools, the plugin JAR, one Paper API and its dependencies on the classpath. The check uses public method handles. It does not resolve reflection strings, validate packet formats or execute the server. In 0.19.1, recipes remain available in the Guide if the server-specific preview is unavailable.

## Integration coverage

- MockBukkit 26.1.2 with a second test plugin cancelling or replacing a projectile at HIGHEST. No stale flight entry, Sonic cooldown or Silence marker remained.
- Explicit item-use denial leaves Finder charges and cooldown alone. World PvP and team friendly fire, foreign bow models, other resource packs and existing custom pack URLs are covered by automated tests.
- The default URL delivered a byte-identical copy of the bundled 0.13.0 ZIP. Its declared range is 84.0 through 104.99. Model checks and metadata comparisons do not verify client rendering.
- Charge cues use two small stationary dust spawns offset from the sight line. Geometry checked across 925 yaw and pitch combinations. Check the appearance in first person at your FOV.

## Live checks before release

Use a backed-up world. Join with a clean client, accept the pack, then verify the bow at each draw stage, a wall crystal and the guide. Try the Finder and region-protected blocks. Test both direct and area effects in a no-combat zone. Generic event cancellation alone cannot guarantee protection from every particle, status or velocity effect. Test other packs overriding minecraft:bow together. Verify copy previews and successful inventory transfers. Abandoned Camp loot needs 26.3 or later. No Folia, proxy or named third-party plugin certification is implied.

[Paper API metadata](https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/maven-metadata.xml) · [Resource format data](https://raw.githubusercontent.com/misode/mcmeta/summary/versions/data.json)
