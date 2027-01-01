# BowSmith 0.16.0 • Load and inventory checks

Run `mvn clean package` on Java 25. Look for MOCK16 and LOAD16 in the log. These numbers measure simulated work and test-harness allocations. They cannot establish a live player limit or predict Paper TPS.

| Archers | Arrows spawned | Tracked after removal | Mock thread allocations (MiB) | Preview peak calls/tick before → after | Vortex calls/600 ticks before → after | Chunk candidates/scan before → after |
|---:|---:|---:|---:|---:|---:|---:|
|10|60|0|8.09|200 → 80|24000 → 24000|121.35 → 15.93|
|25|150|0|2.67|500 → 180|60000 → 30000|123.72 → 16.64|
|50|300|0|6.18|1000 → 340|120000 → 40000|122.98 → 16.83|
|100|600|0|15.65|2000 → 680|240000 → 80000|123.47 → 17.59|

- Burst016Test launches five spirits per main arrow with a fixed spawn origin in MockBukkit. Arrows are then removed and the flight registry is ticked. Allocations include mock entities and first-run initialization. These are transient bytes, not retained heap size.
- Load016Test uses consecutive player IDs, five ready spirits per player and a separate sustained vortex scenario. Counts are particle calls before network fan-out. The preview rate per user is unchanged. Actual peak smoothing depends on entity IDs.
- Finder simulations use ten scans per player, a nearby target within 48 horizontal blocks at the same elevation, and loaded terrain. No-target scans still cover all eligible chunks. FinderTest checks distance ties, stale records, negative coordinates, height and unchanged loaded chunk count.
- StabilityTest exercises 50 insert/remove cycles with a stack of 64 gems on an unbreakable test bow because MockBukkit lacks the durability tooltip reset. Separate tests check ownership, changed selection during drag, stale clicks, quick closing, disconnects and protected recipes.

## Live checks still needed

On a disposable Paper world, compare baseline and upgraded bows at the same player count. Record tick duration, heap after cooldowns and particle traffic. Repeat with players clustered together and spread out. Check a normal breakable bow after removing its last gem. Repeat quick-close and cursor tests with latency. Verify the original stack, socket contents, durability and XP after reconnecting.
