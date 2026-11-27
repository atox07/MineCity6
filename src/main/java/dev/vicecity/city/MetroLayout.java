package dev.vicecity.city;

import com.google.gson.Gson;
import dev.vicecity.city.CityLayout.Point;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Released v2 map data. Geometry and graph use the same absolute coordinates. */
public record MetroLayout(CityLayout network, List<Street> streets, List<Lot> lots,
                          List<BusStop> busStops, List<DistrictInfo> districts, Map<String, String> laneRoles) {
    public MetroLayout {
        streets = List.copyOf(streets);
        lots = List.copyOf(lots);
        busStops = List.copyOf(busStops);
        districts = List.copyOf(districts);
        laneRoles = Map.copyOf(laneRoles);
    }

    public static MetroLayout city() { return Data.LAYOUT; }
    public static NavigationNetwork navigation() { return Data.NAVIGATION; }

    private static final class Data {
        private static final MetroLayout LAYOUT = read();
        private static final NavigationNetwork NAVIGATION = new NavigationNetwork(LAYOUT.network());

        private static MetroLayout read() {
            try (var stream = Objects.requireNonNull(MetroLayout.class.getResourceAsStream(
                    "/data/vicecity/city/metro_v2.json"), "Missing metropolitan layout");
                 var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return new Gson().fromJson(reader, MetroLayout.class);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not read metropolitan layout", exception);
            }
        }
    }

    public record Street(String id, String style, int half, boolean sidewalk, List<Point> points,
                         String startJunction, String endJunction, boolean oneWay) {
        public Street { points = List.copyOf(points); }
    }
    public record Lot(String id, String name, String form, String palette, int floors, int minX, int minZ,
                      int maxX, int maxZ, boolean north, Point entrance, Point frontage) {}
    public record BusStop(String id, Point position, String streetId) {}
    public record DistrictInfo(String id, String name, List<Integer> bounds, String character) {
        public DistrictInfo { bounds = List.copyOf(bounds); }
    }
}

