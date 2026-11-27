# Architecture

## 0.2 generation and save compatibility

The same vicecity:urban codec accepts layout_version 1 or 2. The absent field defaults to 1, so existing saves decode with the same terrain and 192-block dimension definition. The city update uses the distinct level key vicecity:vice_city_v2 and a 256-block height. The original map definition persists, and the original level key is accessible through /vicecity legacy.

MetroLayout reads metro_v2.json and exposes the CityLayout and NavigationNetwork interfaces used by 0.1. Existing graph records retain their IDs and coordinates. A separate streets table defines the world geometry of the new sections, including half-width, centerline elevation, sidewalks and one-way roads. Lane roles describe outer and dedicated right-turn lanes. Distinct junction IDs at different elevations keep overpasses separate from the ground-level graph. Bus stops and waterfront landmarks use the same POI and pedestrian indexes. Map layers use inclusive X/Z rectangles.

MetroTerrain retains the core terrain in the new dimension and adds low ridges, dune vegetation, an inlet and canal-separated shores. MetroRoads places street surfaces and markings, bridge decks, piers and underpasses from the authored polylines. MetroWorld indexes buildings, fixtures and access paths by chunk. The same clipped painters serve height and column queries. No district-wide array is allocated during chunk generation.

MetroBuildings adds glazed setback towers, narrow homes and balcony blocks, retail halls, warehouses, marina clubs, Art Deco extensions and open parking garages. Stair and floor placement uses local coordinates transformed by each lot's facing. Styles have distinct massing, floors, access and rooflines. The Creative tab selects items from the complete registered vicecity namespace and sorts them by use, including newly registered items.

Run tools/make_assets.py to regenerate block and item assets, tools/make_metro.py to export the new map, and tools/verify.py to check both layout contracts. Do not edit a released layout to regenerate an existing save in place. Give changed geometry its own layout version and dimension key.

## Original layout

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

The 512 by 512 original map bounds use inclusive X/Z coordinates from 0 through 511. The occupied island is smaller than the bounds and ocean continues outside them. Pavement is at Y=64 and ocean water reaches Y=62. Aster Plaza is at X=458, Y=65, Z=215. The new city begins at Crownline Plaza at X=375, Y=65, Z=553. Both commands check the live world for a solid floor and two air blocks and search nearby if the landing cell has been edited.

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

