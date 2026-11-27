# Vice City

Vice City is an original coastal sandbox for Minecraft Java 1.21.1. Version 0.2.0 covers a 1024 × 1024 map with an Art Deco hotel strip, downtown towers, pastel residential streets, a commercial district, a shipyard, a marina and island neighborhoods connected by bridges.

## Build on GitHub

1. Extract the ZIP. Commit the extracted files to the root of a GitHub repository, including the hidden .github directory.
2. Open **Actions → Build Vice City → Run workflow**. GitHub runs manual workflows from the default branch, so commit the workflow there first.
3. Open the completed run, download the **Vice-City-Forge-1.21.1** artifact and extract vice-city-0.2.0.jar.

The runner installs Java 21 and Gradle 8.8, validates the resources, resolves Forge and compiles the mod. No local build or dependencies outside the standard Forge stack are required.

## Visit the district

Install Forge 52.1.0 for Minecraft Java 1.21.1 and replace any earlier Vice City JAR in the instance's mods directory. For multiplayer, install the same JAR on the client and server. Start a world and enter **/vicecity** to reach Crownline Plaza in dimension vicecity:vice_city_v2. Open the **Vice City** Creative tab to browse the mod's building materials, road furniture, signs and models.

### Upgrade a 0.1.x save

1. Back up the complete world while it is closed.
2. Replace the mod JAR, then load the world normally. Join the new dimension with **/vicecity**.
3. Use **/vicecity legacy** to return to the original city at Aster Plaza. Old builds, containers and edited chunks remain in vicecity:vice_city. The new city generates separate chunks in vicecity:vice_city_v2.

For a fresh generation of the whole 0.2 map, create a new world and run **/vicecity**. To reset only the 0.2 dimension in a test copy, first move any players to the Overworld, close the world, and move dimensions/vicecity/vice_city_v2 out of that copy. On reopening, **/vicecity** generates the 0.2 dimension again. This resets player edits in that dimension. Leave dimensions/vicecity/vice_city in place to retain 0.1 chunks.

Traffic lights, fuel pumps, emblems and furniture are static fixtures. The road and walking graphs already include the new bridges, intersections, stops and points of interest. Exterior and interior lighting use block light and the dimension follows Minecraft's day and night cycle.

See [ARCHITECTURE.md](ARCHITECTURE.md), [PROGRESS.md](PROGRESS.md) and [ROADMAP.md](ROADMAP.md) for implementation details, verification and future milestones.

