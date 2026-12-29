package com.naren.ablecity.config;

import com.naren.ablecity.model.Place;
import com.naren.ablecity.model.RouteEdge;
import com.naren.ablecity.model.SurfaceType;
import com.naren.ablecity.repository.PlaceRepository;
import com.naren.ablecity.repository.RouteEdgeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds a small sample city (around Salem, Tamil Nadu) so the MVP works
 * immediately. Note the deliberate demo case:
 *   Central Station -> Public Library
 *   - Direct path: 200 m but 12 steps, no ramp  (walking route)
 *   - Via Central Park: 550 m, step-free        (wheelchair route)
 * Same start and destination, different correct answer per mode.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final PlaceRepository places;
    private final RouteEdgeRepository edges;

    public DataSeeder(PlaceRepository places, RouteEdgeRepository edges) {
        this.places = places;
        this.edges = edges;
    }

    @Override
    public void run(String... args) {
        if (places.count() > 0) return;

        Place station    = new Place("Central Station", "Station",    11.6643, 78.1460, true,  true);
        Place hospital   = new Place("City Hospital",   "Hospital",   11.6670, 78.1480, true,  true);
        Place park       = new Place("Central Park",    "Park",       11.6655, 78.1500, true,  false);
        Place library    = new Place("Public Library",  "Library",    11.6665, 78.1525, true,  true);
        Place university = new Place("University",      "Education",  11.6700, 78.1520, true,  true);
        Place mall       = new Place("Shopping Mall",   "Shopping",   11.6680, 78.1550, true,  true);
        Place busStand   = new Place("Bus Stand",       "Station",    11.6710, 78.1570, false, false);
        Place museum     = new Place("City Museum",     "Museum",     11.6725, 78.1540, true,  false);

        places.saveAll(List.of(station, hospital, park, library,
                university, mall, busStand, museum));

        edges.saveAll(List.of(
            // from, to, distance m, slope %, steps, surface, hasRamp
            new RouteEdge(station, park,       300, 1.0, 0,  SurfaceType.SMOOTH, false),
            new RouteEdge(park, library,       250, 2.0, 0,  SurfaceType.SMOOTH, false),
            new RouteEdge(station, library,    200, 3.0, 12, SurfaceType.ROUGH,  false), // steps shortcut
            new RouteEdge(station, hospital,   400, 1.0, 0,  SurfaceType.SMOOTH, false),
            new RouteEdge(hospital, park,      320, 2.0, 0,  SurfaceType.SMOOTH, false),
            new RouteEdge(hospital, university,350, 4.0, 0,  SurfaceType.SMOOTH, false),
            new RouteEdge(park, university,    500, 5.0, 0,  SurfaceType.COBBLE, false),
            new RouteEdge(library, mall,       300, 2.0, 6,  SurfaceType.SMOOTH, true),  // steps + ramp
            new RouteEdge(mall, busStand,      450, 6.0, 0,  SurfaceType.ROUGH,  false),
            new RouteEdge(busStand, museum,    280, 1.0, 0,  SurfaceType.SMOOTH, false),
            new RouteEdge(university, museum,  600, 7.0, 0,  SurfaceType.GRAVEL, false),
            new RouteEdge(mall, museum,        380, 3.0, 20, SurfaceType.SMOOTH, false)  // steps, no ramp
        ));
    }
}
