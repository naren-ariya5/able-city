package com.naren.ablecity.controller;

import com.naren.ablecity.dto.Dtos.*;
import com.naren.ablecity.model.Place;
import com.naren.ablecity.model.RouteEdge;
import com.naren.ablecity.repository.PlaceRepository;
import com.naren.ablecity.repository.RouteEdgeRepository;
import com.naren.ablecity.service.AccessibilityRouter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final PlaceRepository places;
    private final RouteEdgeRepository edges;
    private final AccessibilityRouter router = new AccessibilityRouter();

    public RouteController(PlaceRepository places, RouteEdgeRepository edges) {
        this.places = places;
        this.edges = edges;
    }

    /**
     * POST /api/routes  { "fromPlaceId": 1, "toPlaceId": 5, "wheelchairMode": true }
     * Returns the accessibility-weighted best route, or 404 if no passable
     * route exists in the requested mode.
     */
    @PostMapping
    public ResponseEntity<?> calculate(@RequestBody RouteRequest req) {
        if (req.fromPlaceId() == null || req.toPlaceId() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "fromPlaceId and toPlaceId are required"));
        }
        List<Place> allPlaces = places.findAll();
        List<RouteEdge> allEdges = edges.findAll();

        return router.findRoute(allPlaces, allEdges,
                        req.fromPlaceId(), req.toPlaceId(), req.wheelchairMode())
                .<ResponseEntity<?>>map(result -> ResponseEntity.ok(toResponse(result)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                        "error", req.wheelchairMode()
                                ? "No step-free route found between these places"
                                : "No route found between these places")));
    }

    private RouteResponse toResponse(AccessibilityRouter.RouteResult result) {
        List<LegResponse> legs = result.legs().stream().map(leg -> {
            RouteEdge e = leg.edge();
            String note;
            if (e.getSteps() > 0 && e.isHasRamp()) note = e.getSteps() + " steps, ramp available";
            else if (e.getSteps() > 0) note = e.getSteps() + " steps, no ramp";
            else if (e.getSlopePercent() >= 6) note = "Steep slope " + e.getSlopePercent() + "%";
            else note = "Step-free";
            return new LegResponse(leg.from().getName(), leg.to().getName(),
                    e.getDistanceMeters(), e.getSlopePercent(), e.getSteps(),
                    e.getSurface().name(), e.isHasRamp(), note);
        }).toList();

        String summary = String.format("%s route: %.0f m via %d segment(s), accessibility score %d/100",
                result.wheelchairMode() ? "Wheelchair-friendly" : "Walking",
                result.totalDistanceMeters(), legs.size(), result.accessibilityScore());

        return new RouteResponse(
                result.path().stream().map(Place::getName).toList(),
                legs, result.totalDistanceMeters(),
                result.accessibilityScore(), result.wheelchairMode(), summary);
    }
}
