package com.naren.ablecity.model;

import jakarta.persistence.*;

/**
 * A walkable path segment between two places (an edge in the routing graph).
 * Accessibility attributes (slope, steps, surface, ramp) are what make
 * Able City different from a normal shortest-path router.
 * Edges are treated as bidirectional.
 */
@Entity
@Table(name = "route_edges")
public class RouteEdge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Place fromPlace;

    @ManyToOne(optional = false)
    private Place toPlace;

    private double distanceMeters;

    /** Gradient in percent. Wheelchair guidance: <=5% easy, 5-8% hard, >8% very hard. */
    private double slopePercent;

    /** Number of steps on this segment. */
    private int steps;

    @Enumerated(EnumType.STRING)
    private SurfaceType surface;

    /** True if a ramp/lift provides a step-free alternative on this segment. */
    private boolean hasRamp;

    public RouteEdge() {}

    public RouteEdge(Place fromPlace, Place toPlace, double distanceMeters,
                     double slopePercent, int steps, SurfaceType surface, boolean hasRamp) {
        this.fromPlace = fromPlace;
        this.toPlace = toPlace;
        this.distanceMeters = distanceMeters;
        this.slopePercent = slopePercent;
        this.steps = steps;
        this.surface = surface;
        this.hasRamp = hasRamp;
    }

    public Long getId() { return id; }
    public Place getFromPlace() { return fromPlace; }
    public Place getToPlace() { return toPlace; }
    public double getDistanceMeters() { return distanceMeters; }
    public double getSlopePercent() { return slopePercent; }
    public int getSteps() { return steps; }
    public SurfaceType getSurface() { return surface; }
    public boolean isHasRamp() { return hasRamp; }
}
