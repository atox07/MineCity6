package dev.vicecity.city;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Versioned, immutable city geometry shared by terrain and navigation. */
public record CityLayout(
        int schemaVersion, String dimension, List<Integer> mapBounds, int height, int groundY, int seaY,
        Point arrival, List<Integer> axesX, List<Integer> axesZ, List<Parcel> parcels,
        List<Node> junctions, List<Road> roads, List<Lane> lanes, List<Turn> turns,
        List<Node> pedestrianNodes, List<Footpath> footpaths, List<Spawn> spawns, List<Poi> pois,
        Map<String, List<Integer>> mapLayers) {

    public CityLayout {
        if (schemaVersion != 1 && schemaVersion != 2) {
            throw new IllegalArgumentException("Unsupported city layout version: " + schemaVersion);
        }
        mapBounds = List.copyOf(mapBounds);
        axesX = List.copyOf(axesX);
        axesZ = List.copyOf(axesZ);
        parcels = List.copyOf(parcels);
        junctions = List.copyOf(junctions);
        roads = List.copyOf(roads);
        lanes = List.copyOf(lanes);
        turns = List.copyOf(turns);
        pedestrianNodes = List.copyOf(pedestrianNodes);
        footpaths = List.copyOf(footpaths);
        spawns = List.copyOf(spawns);
        pois = List.copyOf(pois);
        mapLayers = mapLayers.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }

    public static CityLayout demo() { return Demo.LAYOUT; }
    public static NavigationNetwork navigation() { return Demo.NAVIGATION; }

    private static final class Demo {
        private static final CityLayout LAYOUT = read();
        private static final NavigationNetwork NAVIGATION = new NavigationNetwork(LAYOUT);
        private static CityLayout read() {
            try (var stream = Objects.requireNonNull(CityLayout.class.getResourceAsStream(
                    "/data/vicecity/city/demo_v1.json"), "Missing Vice City layout");
                 var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return new Gson().fromJson(reader, CityLayout.class);
            } catch (IOException error) {
                throw new IllegalStateException("Could not read Vice City layout", error);
            }
        }
    }

    public record Point(int x, int y, int z) {}
    public record Heading(int x, int z) {}
    public record Node(String id, Point position) {}
    public record Road(String id, String name, String fromNode, String toNode, int width, int speedKph) {}
    public record Lane(String id, String roadId, String fromNode, String toNode, Heading heading,
                       int width, List<Point> points) {
        public Lane { points = List.copyOf(points); }
    }
    public record Turn(String id, String viaNode, String fromLane, String toLane, String kind, List<Point> points) {
        public Turn { points = List.copyOf(points); }
    }
    public record Footpath(String id, String fromNode, String toNode, String kind, List<Point> points) {
        public Footpath { points = List.copyOf(points); }
    }
    public record Spawn(String id, String kind, String targetId, Point position) {}
    public record Poi(String id, String name, String kind, Point position, String pedestrianNode, String parcelId) {}
    public enum Kind { HOTEL, APARTMENT, SHOP, MARKET, FUEL, OFFICE, PARK, PARKING }
    public record Parcel(String id, String name, Kind kind, String palette, int floors, int minX, int maxX,
                         int minZ, int maxZ, boolean north, Point entrance) {}
}

