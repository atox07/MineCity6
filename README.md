# Vice City

Vice City is an original coastal sandbox district for Minecraft Java 1.21.1. The first release contains Aster Plaza, an Art Deco hotel strip, apartments with balconies, independent shops, supermarkets, offices, fuel stations, parking, tropical gardens and an oceanfront pier.

## Build on GitHub

1. Extract the ZIP. Commit the extracted files to the root of a GitHub repository, including the hidden .github directory.
2. Open **Actions → Build Vice City → Run workflow**. GitHub runs manual workflows from the default branch, so commit the workflow there first.
3. Open the completed run, download the **Vice-City-Forge-1.21.1** artifact and extract vice-city-0.1.1.jar.

The runner installs Java 21 and Gradle 8.8, validates the resources, resolves Forge and compiles the mod. No local build or dependencies outside the standard Forge stack are required.

## Visit the district

Install Forge 52.1.0 for Minecraft Java 1.21.1 and place the JAR in the instance's mods directory. Remove the 0.1.0 JAR from that folder if upgrading. For multiplayer, install the JAR on the client and server. Start a world and enter **/vicecity** to arrive at Aster Plaza in dimension vicecity:vice_city. The command is available to players without administrator privileges. The world keeps its normal starting dimension. A new world is the simplest way to try the first build.

Traffic lights, fuel pumps, emblems and furniture are static fixtures. Exterior and interior lighting uses block light and the dimension follows Minecraft's day and night cycle.

See [ARCHITECTURE.md](ARCHITECTURE.md), [PROGRESS.md](PROGRESS.md) and [ROADMAP.md](ROADMAP.md) for implementation details, verification and future milestones.

