package com.naren.ablecity.service;

import com.naren.ablecity.model.Place;
import com.naren.ablecity.model.RouteEdge;

import java.util.*;

/**
 * Core routing engine: Dijkstra over the city graph where the "cost" of a
 * path segment is not just distance, but distance weighted by how hard the
 * segment is for a wheelchair user.
 *
 * Cost model (wheelchair mode):
 *   - Steps with no ramp  -> segment is EXCLUDED (impassable).
 *   - Slope > 12%         -> segment is EXCLUDED (unsafe gradient).
 *   - Slope penalty       -> cost *= (1 + slopePercent / 10)   e.g. 8% slope = 1.8x
 *   - Surface penalty     -> cost *= surface.wheelchairFactor() e.g. gravel = 2.5x
 *   - Steps with a ramp   -> small fixed penalty (ramp detour effort).
 *
 * In walking mode the cost is plain distance (steps only add a tiny penalty),
 * which is why the "shortest" route and the "accessible" route often differ —
 * that difference is the whole point of Able City.
 *
 * This class is deliberately framework-free (no Spring) so the algorithm can
 * be unit-tested in isolation and later extracted into a routing microservice.
 */
public class AccessibilityRouter {

    public static final double MAX_WHEELCHAIR_SLOPE_PERCENT = 12.0;

    /** One traversed segment of a computed route. */
    public record Leg(Place from, Place to, RouteEdge edge, double cost) {}

    /** Result of a route calculation. */
    public record RouteResult(List<Place> path, List<Leg> legs,
                              double totalDistanceMeters, double totalCost,
                              int accessibilityScore, boolean wheelchairMode) {}

    /** Weighted cost of one segment, or empty if impassable in this mode. */
    public Optional<Double> segmentCost(RouteEdge edge, boolean wheelchairMode) {
        if (!wheelchairMode) {
            // Walking: distance + small effort per step.
            return Optional.of(edge.getDistanceMeters() + edge.getSteps() * 2.0);
        }
        if (edge.getSteps() > 0 && !edge.isHasRamp()) {
            return Optional.empty(); // steps, no ramp -> impassable
        }
        if (edge.getSlopePercent() > MAX_WHEELCHAIR_SLOPE_PERCENT) {
            return Optional.empty(); // dangerously steep
        }
        double cost = edge.getDistanceMeters();
        cost *= (1.0 + edge.getSlopePercent() / 10.0);   // slope penalty
        cost *= edge.getSurface().wheelchairFactor();     // surface penalty
        if (edge.getSteps() > 0 && edge.isHasRamp()) {
            cost += 30.0; // ramp exists but takes extra effort/detour
        }
        return Optional.of(cost);
    }

    /**
     * Dijkstra shortest path (by accessibility-weighted cost) from start to goal.
     * Edges are bidirectional. Returns empty if no passable route exists.
     */
    public Optional<RouteResult> findRoute(List<Place> places, List<RouteEdge> edges,
                                           Long startId, Long goalId, boolean wheelchairMode) {
        Map<Long, Place> byId = new HashMap<>();
        for (Place p : places) byId.put(p.getId(), p);
        if (!byId.containsKey(startId) || !byId.containsKey(goalId)) {
            return Optional.empty();
        }

        // Build adjacency list: placeId -> list of (edge, neighbourId, cost)
        record Neighbour(RouteEdge edge, Long toId, double cost) {}
        Map<Long, List<Neighbour>> adjacency = new HashMap<>();
        for (RouteEdge e : edges) {
            Optional<Double> cost = segmentCost(e, wheelchairMode);
            if (cost.isEmpty()) continue;
            Long a = e.getFromPlace().getId();
            Long b = e.getToPlace().getId();
            adjacency.computeIfAbsent(a, k -> new ArrayList<>()).add(new Neighbour(e, b, cost.get()));
            adjacency.computeIfAbsent(b, k -> new ArrayList<>()).add(new Neighbour(e, a, cost.get()));
        }

        // Dijkstra
        Map<Long, Double> dist = new HashMap<>();
        Map<Long, Long> previous = new HashMap<>();
        Map<Long, RouteEdge> previousEdge = new HashMap<>();
        PriorityQueue<Map.Entry<Long, Double>> queue =
                new PriorityQueue<>(Map.Entry.comparingByValue());
        dist.put(startId, 0.0);
        queue.add(Map.entry(startId, 0.0));
        Set<Long> visited = new HashSet<>();

        while (!queue.isEmpty()) {
            Map.Entry<Long, Double> current = queue.poll();
            Long node = current.getKey();
            if (!visited.add(node)) continue;
            if (node.equals(goalId)) break;
            for (Neighbour n : adjacency.getOrDefault(node, List.of())) {
                double newDist = dist.get(node) + n.cost();
                if (newDist < dist.getOrDefault(n.toId(), Double.MAX_VALUE)) {
                    dist.put(n.toId(), newDist);
                    previous.put(n.toId(), node);
                    previousEdge.put(n.toId(), n.edge());
                    queue.add(Map.entry(n.toId(), newDist));
                }
            }
        }

        if (!dist.containsKey(goalId)) {
            return Optional.empty(); // no passable route in this mode
        }

        // Reconstruct path goal -> start, then reverse.
        List<Place> path = new ArrayList<>();
        List<Leg> legs = new ArrayList<>();
        Long cursor = goalId;
        double totalDistance = 0.0;
        while (!cursor.equals(startId)) {
            Long prev = previous.get(cursor);
            RouteEdge edge = previousEdge.get(cursor);
            legs.add(new Leg(byId.get(prev), byId.get(cursor), edge,
                    segmentCost(edge, wheelchairMode).orElse(0.0)));
            totalDistance += edge.getDistanceMeters();
            path.add(byId.get(cursor));
            cursor = prev;
        }
        path.add(byId.get(startId));
        Collections.reverse(path);
        Collections.reverse(legs);

        int score = accessibilityScore(legs);
        return Optional.of(new RouteResult(path, legs, totalDistance,
                dist.get(goalId), score, wheelchairMode));
    }

    /**
     * 0-100 score: 100 = perfectly step-free, flat, smooth.
     * Deducts for slope, steps without ramp, and rough surfaces,
     * weighted by how much of the route they affect.
     */
    public int accessibilityScore(List<Leg> legs) {
        if (legs.isEmpty()) return 100;
        double total = legs.stream().mapToDouble(l -> l.edge().getDistanceMeters()).sum();
        if (total == 0) return 100;
        double penalty = 0.0;
        for (Leg leg : legs) {
            RouteEdge e = leg.edge();
            double share = e.getDistanceMeters() / total;
            penalty += share * Math.min(e.getSlopePercent(), 12.0) * 3.0;      // slope: up to -36
            if (e.getSteps() > 0 && !e.isHasRamp()) penalty += share * 50.0;   // steps: heavy
            if (e.getSteps() > 0 && e.isHasRamp()) penalty += share * 5.0;     // ramp: light
            penalty += share * (e.getSurface().wheelchairFactor() - 1.0) * 20.0; // surface
        }
        return (int) Math.max(0, Math.min(100, Math.round(100.0 - penalty)));
    }
}
