<img src="pack/pack.png" align="right" width="112" alt="BowSmith bow with Void Walker, Frostbite and two Blood Gems">

# BowSmith

**A Vanilla+ bow progression plugin for Paper** · v0.20.0 beta

Turn a Fletching Table into a bow workshop. Explore structures for templates, mine crystals in amethyst geodes and level up your favorite effects through combat. Players can join with a vanilla Java client.

[Download the plugin](downloads/BowSmith-0.20.0.jar) · [Resource pack](downloads/BowSmith-0.19.0-Resources.zip) · [Player and server guide](docs/Guide.md) · [Release notes](CHANGELOG.md)



## New in this beta

Gem names now appear before the grade. BowSmith restores missing advancement messages when the world rule allows them. Servers with a pack manager can select EXTERNAL. Use the **0.19.0 resource pack** for the updated panels, gem indicators and bow models.

## Build your bow

- **22 templates** — Combine two different effects, including up to one legendary by default. Try Shatter with Levitation to launch targets caught by splinters.
- **Five levels** — Earn XP with hits and kills. Templates keep their progress when moved between bows.
- **Eight optional gemstones** — Choose a bonus and a trade-off. Upgrade a gem to Pristine to remove its penalty.
- **Geode Finder** — Trade with a Journeyman Fletcher to locate nearby crystals in loaded terrain.
- **Broken bows** — Recover installed upgrades at the table even after your bow breaks.

Right-click a Fletching Table, select a bow and shift-click an upgrade. Click **?** for the in-game guide, including crafting grids, level comparisons and loot locations.

## Install on a test server

1. Back up your world and stop the server. Use **Paper with Java 25**. The plugin was compiled against the Paper 26.1.2 API.
2. Place [BowSmith-0.20.0.jar](https://raw.githubusercontent.com/AloisGurtner/BowSmith/main/downloads/BowSmith-0.20.0.jar) in `plugins/`. Remove older BowSmith JARs and restart.
3. Enable the [matching resource pack](https://raw.githubusercontent.com/AloisGurtner/BowSmith/702e733dacdf72bd6a306fe8b8a146d63ca9cf20/downloads/BowSmith-0.19.0-Resources.zip) on your client, or offer it on join as described below.
4. Explore newly generated Overworld terrain for crystal cores. Existing unmarked geodes are not retroactively populated.

### Offer textures on join

New installations offer the current pack automatically. Stock 0.9.1, 0.13.0 and 0.17.0 links with an automatic checksum migrate on startup. If you have a custom configuration, check these values in `plugins/BowSmith/config.yml` and run `/bow reload` as an operator.

```yaml
resource-pack:
  mode: AUTO
  url: "https://raw.githubusercontent.com/AloisGurtner/BowSmith/702e733dacdf72bd6a306fe8b8a146d63ca9cf20/downloads/BowSmith-0.19.0-Resources.zip"
  sha1: auto
```

AUTO offers the pack on join. Existing OPTIONAL settings still work. EXTERNAL leaves delivery to your pack manager, which must include BowSmith's files. In AUTO or REQUIRED mode players can retry with `/bow pack`. The client’s server resource pack preference controls the prompt. Use `DISABLED` for manual distribution or `REQUIRED` to enforce the pack. Test the URL in optional mode first. Custom crystal skins require the pack.

## Beta status

221 automated tests passed for this build. Live testing is still needed for multiplayer combat, client rendering and the pack prompt. [Report an issue](https://github.com/AloisGurtner/BowSmith/issues) with your Paper build, client version and steps to reproduce it.

## Build

With JDK 25 and Maven, run `mvn package`. The generated resource pack assets are included. To rebuild the pack, run `node build-pack.cjs` and `node check-pack.cjs` with ImageMagick and zip installed **before** compiling the JAR. The published checksum is pinned to the hosted ZIP. For custom builds, host your ZIP and set its URL and SHA-1 in config.yml.

[Detailed reference](docs/Guide.md) · [Download checksums](downloads/SHA256SUMS)

## License

The [BowSmith Source-Available License](LICENSE) allows free server use, private modifications, and delivery of a merged resource pack to your players. You may include official, unmodified releases in free modpacks and server packs with credit, the project link and a copy of the license. Small code excerpts may be reused with credit under section 4.

Credit: [BowSmith by Alois Gurtner](https://github.com/AloisGurtner/BowSmith)

**Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.**
