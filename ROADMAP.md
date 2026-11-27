# Roadmap

| Milestone | Scope |
| --- | --- |
| 0.2 validation | Check both dimensions on the client and dedicated server, review ramps and interior circulation, and profile chunk generation while crossing the canals. |
| 0.2 district tooling | Add developer overlays for lane and pedestrian alignment and district authoring tools. The current build has versioned geometry and two retained dimension keys. |
| 0.3 mobility | Prototype driveable vehicles and validated lane following, then add pedestrian movement, active signals, traffic and bus routes. |
| 0.4 map and navigation | Add route planning on the directed graph, map projections, POI search, a minimap and a custom pause-map interface. |
| 0.5 city expansion | Expand the coastal network towards 4096 by 4096 in districts. Set profiling targets for chunk generation, lighting and memory as density grows. |
| Later gameplay | Design and implement police, wanted states, combat, missions and protagonist switching as separate systems. |

At each expansion preserve existing district data and IDs. For layout changes, pick a compatible world-version strategy before replacing a published chunk generator or coordinate contract.

