# Architecture

| Module | Responsibility |
| --- | --- |
| dev.vicecity | Forge registration and player arrival |
| dev.vicecity.city | Immutable layout schema, persistent IDs and navigation indexes |
| dev.vicecity.world | Custom chunk generator, coastal terrain, chunk clipping, streetscape and spatial indexing |
| dev.vicecity.building | Landmark profiles, orientation, façades, indoor layouts and outdoor lots |
| dev.vicecity.content | Blocks, block items, fixture shapes and light levels |
| assets/vicecity | Original textures, block models, item models and English translations |
| data/vicecity | Dimension, biome, loot tables and city layout |
| tools | Deterministic layout and asset exporters and static verifier |

## World generation

The dimension uses an original fixed biome and registers vicecity:urban in the chunk generator codec registry. The terrain renderer writes stone, shore, water and street surfaces. A second pass applies only the painters indexed for the current chunk. ChunkCanvas clips every write in X/Z, including buildings that span multiple chunks. Heightmaps are primed after the terrain and details are placed. The same terrain and detail painters also serve column and height queries. Natural generation hooks for structures, carvers and biome decoration are empty and the biome has empty spawn tables.

The 512 by 512 map bounds use inclusive X/Z coordinates from 0 through 511. The occupied island is smaller than the bounds and ocean continues outside them. Pavement is at Y=64 and ocean water reaches Y=62. Arrival at X=458, Y=65, Z=215 is surrounded by a clear paved area. The command checks the live world for a solid floor and two air blocks and searches nearby if the landing cell has been edited.

## Buildings

Parcels have a stable ID, footprint, facing, storey count, entrance coordinate, palette and use. BuildingCanvas transforms front-relative geometry into world coordinates. Each storey has its own floor and interior. Multi-storey profiles share a stair and landing system, while retail, hotel, residential and office profiles place distinct partitions, furniture and lighting. Fuel stations use a walk-in shop and separate forecourt. Park and parking parcels use separate outdoor painters.

## Navigation contract

The project ships data/vicecity/city/demo_v1.json. Its source is tools/make_layout.py. Runtime generation consumes the same layout as future map and traffic consumers. CityLayout.navigation() provides indexed junctions, lanes, points of interest, lane connections and pedestrian paths. Coordinates are absolute Minecraft block coordinates, X east and Z south. For entity centers, add 0.5 to X and Z. Y is the walking or driving height and is already absolute.

- Road links carry street names, widths, endpoints and advisory speeds. Two directed lanes per street carry heading, width and centerline coordinates.
- Turns connect lane ends at junctions and carry centerline waypoints and turn types. There are no U-turn links in the demo. Transport can apply role-specific rules to the same connection data.
- Pedestrian edges are bidirectional and typed as sidewalk, crossing, promenade or entrance. An edge's points run from fromNode to toNode and can be reversed when traversing the opposite direction.
- Spawn points reference a directed lane or a pedestrian node. POIs reference an entrance node and, where applicable, a parcel.
- Map bounds, road geometry, parcel footprints, the waterfront layers and icon categories are ready to project into a minimap or full map. UI and route selection are outside the v0.1 generator.

The district grid and its uses are authored. Random seeds do not change the city. Add districts by authoring new coordinate ranges and parcels and indexing their painters. Keep existing parcel and POI IDs, and keep v1 geometry available to saves. Changing the layout cannot update already generated chunks. See the roadmap for versioning before a public map expansion.

