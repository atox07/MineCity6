package dev.vicecity.world;

import dev.vicecity.city.CityLayout.Point;
import java.util.ArrayList;
import java.util.List;

record StreetGeometry(List<Leg> legs, double length, int minX, int minZ, int maxX, int maxZ) {
    StreetGeometry(List<Point> line) {
        this(legs(line), total(line),
                line.stream().mapToInt(Point::x).min().orElseThrow(),
                line.stream().mapToInt(Point::z).min().orElseThrow(),
                line.stream().mapToInt(Point::x).max().orElseThrow(),
                line.stream().mapToInt(Point::z).max().orElseThrow());
    }

    private static List<Leg> legs(List<Point> line) {
        var legs = new ArrayList<Leg>();
        double start = 0;
        for (int i = 1; i < line.size(); i++) {
            Point a = line.get(i - 1), b = line.get(i);
            double dx = b.x() - a.x(), dz = b.z() - a.z();
            double length = Math.hypot(dx, dz);
            if (length == 0) continue;
            legs.add(new Leg(a, b, dx, dz, length, start));
            start += length;
        }
        return List.copyOf(legs);
    }

    private static double total(List<Point> line) {
        double sum = 0;
        for (int i = 1; i < line.size(); i++) {
            sum += Math.hypot(line.get(i).x() - line.get(i - 1).x(), line.get(i).z() - line.get(i - 1).z());
        }
        return sum;
    }

    Hit nearest(int x, int z) {
        Leg best = null;
        double squared = Double.POSITIVE_INFINITY;
        double along = 0;
        for (Leg leg : legs) {
            double t = leg.position(x, z);
            double rx = x - leg.a.x() - leg.dx * t, rz = z - leg.a.z() - leg.dz * t;
            double distance = rx * rx + rz * rz;
            if (distance < squared) {
                best = leg;
                squared = distance;
                along = t;
            }
        }
        if (best == null) return new Hit(Double.POSITIVE_INFINITY, 0, 0, 0, true);
        return new Hit(Math.sqrt(squared), best.start + best.length * along,
                (int) Math.round(best.a.y() + (best.b.y() - best.a.y()) * along),
                (best.dx * (z - best.a.z()) - best.dz * (x - best.a.x())) / best.length,
                Math.abs(best.dx) >= Math.abs(best.dz));
    }

    Point at(double distance, double offset) {
        Leg best = legs.getLast();
        for (Leg leg : legs) {
            if (distance <= leg.start + leg.length) {
                best = leg;
                break;
            }
        }
        double t = (distance - best.start) / best.length;
        return new Point((int) Math.round(best.a.x() + best.dx * t - best.dz * offset / best.length),
                (int) Math.round(best.a.y() + (best.b.y() - best.a.y()) * t),
                (int) Math.round(best.a.z() + best.dz * t + best.dx * offset / best.length));
    }

    record Leg(Point a, Point b, double dx, double dz, double length, double start) {
        double position(int x, int z) {
            return Math.clamp(((x - a.x()) * dx + (z - a.z()) * dz) / (length * length), 0, 1);
        }
    }
    record Hit(double distance, double along, int driveY, double lateral, boolean eastWest) {}
}

