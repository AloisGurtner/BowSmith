<img src="pack/pack.png" align="right" width="104" alt="BowSmith bow">

# BowSmith

**A Vanilla+ bow progression plugin for Paper** · v0.9.1 beta

Turn a Fletching Table into a bow workshop. Explore structures for templates, mine crystals in amethyst geodes and level up your favorite effects through combat. Players can join with a vanilla Java client.

[Download the plugin](downloads/BowSmith-0.9.1.jar) · [Resource pack](downloads/BowSmith-0.9.1-Resources.zip) · [Player and server guide](docs/Guide.md) · [Release notes](CHANGELOG.md)

![Fletching Table preview with two template slots, two crystal slots and a help button](docs/Fletching-Table.png)

## Build your bow

- **19 templates** — Combine two different effects, including up to one legendary. Try Shatter with Levitation to launch targets caught by splinters.
- **Five levels** — Earn XP with hits and kills. Templates keep their progress when moved between bows.
- **Eight optional gemstones** — Choose a bonus and a trade-off. Upgrade a gem to Pristine to remove its penalty.
- **Geode Finder** — Trade with a Journeyman Fletcher to locate nearby crystals in loaded terrain.
- **Broken bows** — Recover installed upgrades at the table even after your bow breaks.

Right-click a Fletching Table, select a bow and shift-click an upgrade. Click **?** for the in-game guide, including crafting grids, level comparisons and loot locations.

## Install on a test server

1. Back up your world and stop the server. Use **Paper with Java 25**. The plugin was compiled against the Paper 26.1.2 and 26.4.1 APIs.
2. Place [BowSmith-0.9.1.jar](https://raw.githubusercontent.com/AloisGurtner/BowSmith/main/downloads/BowSmith-0.9.1.jar) in `plugins/`. Remove older BowSmith JARs and restart.
3. Enable the [matching resource pack](https://raw.githubusercontent.com/AloisGurtner/BowSmith/main/downloads/BowSmith-0.9.1-Resources.zip) on your client, or offer it on join as described below.
4. Explore newly generated Overworld terrain for crystal cores. Existing unmarked geodes are not retroactively populated.

### Offer textures on join

Set the following values in `plugins/BowSmith/config.yml` and run `/bow reload` as an operator.

```yaml
resource-pack:
  mode: OPTIONAL
  url: "https://raw.githubusercontent.com/AloisGurtner/BowSmith/main/downloads/BowSmith-0.9.1-Resources.zip"
  sha1: auto
```

Players can retry with `/bow pack`. The client’s server resource pack preference controls the prompt. Use `DISABLED` for manual distribution or `REQUIRED` to enforce the pack. Test the URL in optional mode first. Custom crystal skins require the pack.

## Beta status

109 automated tests passed for this build. Live testing is still needed for multiplayer combat, client rendering and the pack prompt. [Report an issue](https://github.com/AloisGurtner/BowSmith/issues) with your Paper build, client version and steps to reproduce it.

## Build

With JDK 25 and Maven, run `mvn package`. The generated resource pack assets are included. To rebuild the pack, run `node build-pack.cjs` and `node check-pack.cjs` with ImageMagick and zip installed **before** compiling the JAR. This refreshes its bundled pack checksum.

[Detailed reference](docs/Guide.md) · [Download checksums](downloads/SHA256SUMS)

**Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.**
