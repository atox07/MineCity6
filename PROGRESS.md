# Progress

## 0.2.0

- Added the Vice City Creative tab with a custom sunset skyline icon and automatic namespace-based item population.
- Expanded the map to 1024 × 1024 with eight district layers, 58 new parcels and the 24 original parcels. Added dunes, canal crossings, the marina, the Coastal Expressway viaduct and Cypress Circle.
- Added 25 block definitions for signage, fixtures, roadside details and building materials, plus the catalog item.
- Added 79 road segments, bringing the combined graph to 110 roads, 274 directed lanes, 732 pedestrian edges and 94 POIs. Retained all original graph records.
- Shipped the new geometry in a separate dimension and retained explicit access to the legacy city.
- Verified resource and layout consistency, graph connectivity and legacy resource retention. Compiled the Java sources against the installed Forge 52.1.0 libraries and inspected the resulting verification JAR for production mapping compatibility. The full mod startup, migration of a live save, rendering, and interior walkthroughs are pending in-game verification.
- Exercised the actual MetroWorld painters in an isolated Java probe with a substitute block palette. Checked the new arrival point, canal water, a bridge, an elevated span and tower entrances and roofs. Sampled single-column output matched the chunk painter at the same coordinates.

## 0.1.1

- Fixed the Forge 52.1.0 startup linkage error by keeping official Mojang names in the distributed JAR.
- Added a bytecode check before artifact upload to catch accidental SRG remapping.
- Compiled the Java sources against the installed Forge 52.1.0 client libraries. The bytecode check passed on the resulting verification JAR and reproduced the exact rejected field on the 0.1.0 JAR. GitHub Actions and in-game startup still need a run.

## 0.1.0

- Implemented the Forge 52.1.0 project for Minecraft 1.21.1 and Java 21.
- Added the tropical biome, coastal city dimension, custom generator and player arrival command.
- Authored 24 parcels including three Art Deco hotels, apartment blocks, shops, markets, commercial offices, two fuel stations, two car parks and two gardens.
- Added Aster Plaza and a public pier. Created 42 custom blocks, with block states, item models, loot tables and 39 original PNG textures.
- Exported 20 junctions, 31 named street segments, 62 directed lanes, 140 turns, 193 pedestrian edges, 26 POIs and 82 future spawn points.
- Added a GitHub Actions build that can only be started manually.

## Verification

The static checks validate the layout export, unique IDs, both graph connectivity contracts, spawn references, asset links, PNG payloads, resource JSON and the workflow trigger. Java syntax was checked with JDK 21. The Minecraft API surface and Forge, ForgeGradle and Gradle version choices were reviewed against the published mappings and documentation.

Gradle compilation, artifact creation on GitHub, Forge startup, in-game rendering and navigation through interiors remain unverified for this handoff.

### First runtime pass

1. Run the manual build, install the artifact and start a new world with the specified Forge version.
2. Enter /vicecity. Confirm that the player is at Aster Plaza at Y=65 and can walk to the pier and the boulevard.
3. Visit a hotel, apartment, office, market and fuel shop. Check double doors, indoor stairs, landings and adjacent rooms.
4. Inspect westbound and eastbound crossings and both edges of a building across a chunk boundary. Visit again at night.
5. Reopen the save and repeat the appearance check using a second world seed.

