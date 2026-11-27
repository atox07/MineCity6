package dev.vicecity.city;

import dev.vicecity.city.CityLayout.Footpath;
import dev.vicecity.city.CityLayout.Lane;
import dev.vicecity.city.CityLayout.Node;
import dev.vicecity.city.CityLayout.Poi;
import dev.vicecity.city.CityLayout.Turn;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Read-only navigation indexes for future traffic and map consumers. Coordinates are absolute block coordinates. */
public final class NavigationNetwork {
    private final Map<String, Node> junctions;
    private final Map<String, Lane> lanes;
    private final Map<String, Poi> pois;
    private final Map<String, List<Turn>> turnsFromLane;
    private final Map<String, List<Footpath>> walkFromNode;

    public NavigationNetwork(CityLayout layout) {
        junctions = byId(layout.junctions(), Node::id);
        lanes = byId(layout.lanes(), Lane::id);
        pois = byId(layout.pois(), Poi::id);
        turnsFromLane = layout.turns().stream().collect(Collectors.groupingBy(Turn::fromLane,
                Collectors.collectingAndThen(Collectors.toList(), List::copyOf)));
        var incident = new HashMap<String, List<Footpath>>();
        for (Footpath edge : layout.footpaths()) {
            incident.computeIfAbsent(edge.fromNode(), key -> new ArrayList<>()).add(edge);
            incident.computeIfAbsent(edge.toNode(), key -> new ArrayList<>()).add(edge);
        }
        incident.replaceAll((id, paths) -> List.copyOf(paths));
        walkFromNode = Map.copyOf(incident);
    }

    public Map<String, Node> junctions() { return junctions; }
    public Map<String, Lane> lanes() { return lanes; }
    public Map<String, Poi> pois() { return pois; }
    public List<Turn> turnsFrom(String laneId) { return turnsFromLane.getOrDefault(laneId, List.of()); }
    public List<Footpath> walkFrom(String nodeId) { return walkFromNode.getOrDefault(nodeId, List.of()); }

    private static <T> Map<String, T> byId(List<T> values, Function<T, String> key) {
        return values.stream().collect(Collectors.toUnmodifiableMap(key, Function.identity()));
    }
}

