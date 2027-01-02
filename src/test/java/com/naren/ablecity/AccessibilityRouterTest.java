package com.naren.ablecity;

import com.naren.ablecity.model.Place;
import com.naren.ablecity.model.RouteEdge;
import com.naren.ablecity.model.SurfaceType;
import com.naren.ablecity.service.AccessibilityRouter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccessibilityRouterTest {

    private final AccessibilityRouter router = new AccessibilityRouter();

    private Place place(long id, String name) {
        Place p = new Place(name, "Test", 0, 0, true, true);
        p.setId(id);
        return p;
    }

    /** Station(1) -steps-> Library(3) direct; Station -> Park(2) -> Library step-free. */
    private List<Place> places() {
        return List.of(place(1, "Station"), place(2, "Park"), place(3, "Library"));
    }

    private List<RouteEdge> edges(List<Place> p) {
        return List.of(
            new RouteEdge(p.get(0), p.get(2), 200, 3.0, 12, SurfaceType.ROUGH, false),
            new RouteEdge(p.get(0), p.get(1), 300, 1.0, 0, SurfaceType.SMOOTH, false),
            new RouteEdge(p.get(1), p.get(2), 250, 2.0, 0, SurfaceType.SMOOTH, false));
    }

    @Test
    void wheelchairModeAvoidsStepsAndTakesLongerStepFreeRoute() {
        var p = places();
        var result = router.findRoute(p, edges(p), 1L, 3L, true);
        assertTrue(result.isPresent());
        assertEquals(List.of("Station", "Park", "Library"),
                result.get().path().stream().map(Place::getName).toList());
        assertEquals(550.0, result.get().totalDistanceMeters());
        assertTrue(result.get().accessibilityScore() >= 90);
    }

    @Test
    void walkingModeTakesShortestRouteWithSteps() {
        var p = places();
        var result = router.findRoute(p, edges(p), 1L, 3L, false);
        assertTrue(result.isPresent());
        assertEquals(List.of("Station", "Library"),
                result.get().path().stream().map(Place::getName).toList());
        assertEquals(200.0, result.get().totalDistanceMeters());
        // Steps hurt the accessibility score even in walking mode.
        assertTrue(result.get().accessibilityScore() < 70);
    }

    @Test
    void stepsWithRampArePassableInWheelchairMode() {
        var p = places();
        var withRamp = List.of(
            new RouteEdge(p.get(0), p.get(2), 200, 3.0, 12, SurfaceType.SMOOTH, true));
        var result = router.findRoute(p, withRamp, 1L, 3L, true);
        assertTrue(result.isPresent());
    }

    @Test
    void verySteepSlopeIsExcludedInWheelchairMode() {
        var p = places();
        var steep = List.of(
            new RouteEdge(p.get(0), p.get(2), 200, 15.0, 0, SurfaceType.SMOOTH, false));
        assertTrue(router.findRoute(p, steep, 1L, 3L, true).isEmpty());
        assertTrue(router.findRoute(p, steep, 1L, 3L, false).isPresent());
    }

    @Test
    void gravelCostsMoreThanSmoothAtSameDistance() {
        var p = places();
        var smooth = new RouteEdge(p.get(0), p.get(1), 100, 0, 0, SurfaceType.SMOOTH, false);
        var gravel = new RouteEdge(p.get(0), p.get(1), 100, 0, 0, SurfaceType.GRAVEL, false);
        assertTrue(router.segmentCost(gravel, true).orElseThrow()
                > router.segmentCost(smooth, true).orElseThrow());
    }

    @Test
    void unknownPlaceReturnsEmpty() {
        var p = places();
        assertTrue(router.findRoute(p, edges(p), 1L, 99L, true).isEmpty());
    }

    @Test
    void startEqualsGoalReturnsZeroLengthRoute() {
        var p = places();
        var result = router.findRoute(p, edges(p), 1L, 1L, true);
        assertTrue(result.isPresent());
        assertEquals(List.of("Station"),
                result.get().path().stream().map(Place::getName).toList());
        assertEquals(0.0, result.get().totalDistanceMeters());
        assertTrue(result.get().legs().isEmpty());
        assertEquals(100, result.get().accessibilityScore());
    }

    @Test
    void disconnectedGoalReturnsEmpty() {
        var p = places();
        // Only Station -> Park exists; Library is unreachable.
        var partial = List.of(
            new RouteEdge(p.get(0), p.get(1), 300, 1.0, 0, SurfaceType.SMOOTH, false));
        assertTrue(router.findRoute(p, partial, 1L, 3L, true).isEmpty());
        assertTrue(router.findRoute(p, partial, 1L, 3L, false).isEmpty());
    }

    @Test
    void slopeExactlyAtLimitIsStillPassable() {
        var p = places();
        // MAX_WHEELCHAIR_SLOPE_PERCENT is 12; exclusion is strictly above it.
        var atLimit = List.of(
            new RouteEdge(p.get(0), p.get(2), 200, 12.0, 0, SurfaceType.SMOOTH, false));
        assertTrue(router.findRoute(p, atLimit, 1L, 3L, true).isPresent());
        var justOver = List.of(
            new RouteEdge(p.get(0), p.get(2), 200, 12.1, 0, SurfaceType.SMOOTH, false));
        assertTrue(router.findRoute(p, justOver, 1L, 3L, true).isEmpty());
    }
}
