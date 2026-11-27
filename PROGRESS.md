# Progress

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

