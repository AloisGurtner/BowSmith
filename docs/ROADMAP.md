# BowSmith roadmap

Quality first. Keep the current feature set through 1.0.

## 0.13.0 — Geode Finder

- Clock with custom texture and a recognizable fallback.
- Keep durability and the visible cooldown.

## 0.14.0 — Final balancing

- Review 22 effects and their combinations, drop rates and long-term progression.
- Automated comparisons cover primary hit multipliers and selected interactions. Live PvP validation remains open.

## 0.15 — Design and polish

- 0.15.0 includes multiplayer fixes from the balancing pass.
- 0.15.1 includes the project logo, GUI cleanup, quieter guide feedback and field tips.
- Review logo and sound levels in context. Keep the hosted resource pack unchanged until release preparation.

## 0.16.0 — Performance and stability

- MockBukkit bursts through 100 archers complete. Measure tick times with real clients on Paper.
- Automated inventory checks added for pending drags, shared menus and stack conservation. Verify on a live server.
- API and simulated plugin checks complete. See COMPATIBILITY.md for the outstanding live checks.

## 0.17.0 — Operator tuning

- Test the default and Full volley presets, resetting, Signal Fire damage and the short recharge cue.
- Check the new logo in the resource pack list.

## 0.18–0.19.1 — Balance and menus

- Test Spirit arrows with Power, charge times by level, and the revised template descriptions.
- Check Guide tabs and admin tools both with and without the pack.
- Enable the craftable filter and upgrade 8 matching Raw gems with 19 Prism Gems without closing the workbench. Check each grade as ingredients run out.

## 1.0.0 — Release

- Verify the hosted pack download and prompt on a clean client.
- Agree on a license before publishing.
- Prepare screenshots and release pages for Modrinth and Hangar. Consider SpigotMC.

## Open in-game checks

- [ ] Bow trim pixels from 0.12.3, both tips and all draw states
- [ ] Crystal head orientation on floors and walls
- [ ] Hook, Signal Fire and Ironclad
- [ ] Admin menu, guide and sound levels
- [ ] Upgraded skeletons and vanilla bow drops
- [ ] Multiplayer combinations, especially Siege, Sonic and Soul Reaper

## 0.20.0 release preparation

Hangar listing draft in docs/Release.md. Review the license proposal separately. Capture genuine game screenshots of a bow, table and geode. Check an external pack manager on a live server. Confirm platform eligibility before submission.

The Hangar workflow is inactive by default. After creating the project, configure HANGAR_SLUG and HANGAR_ENABLED=true as repository variables and HANGAR_TOKEN as a restricted secret. Publish a stable GitHub release tagged vX.Y.Z with BowSmith-X.Y.Z.jar already attached and a changelog. Prereleases are skipped. The listing links the pack separately. Update that link when the pack changes.
