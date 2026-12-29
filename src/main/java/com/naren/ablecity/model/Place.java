package com.naren.ablecity.model;

import jakarta.persistence.*;

/**
 * A city location that is also a node in the routing graph.
 * In production (PostGIS) latitude/longitude become a GEOMETRY(Point, 4326)
 * column so spatial queries (nearest accessible place, radius search) can run
 * in the database. For the H2 MVP they are plain doubles.
 */
@Entity
@Table(name = "places")
public class Place {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String category; // e.g. Hospital, Park, Station, Library
    private double latitude;
    private double longitude;

    /** Step-free entrance (ramp / lift / level access). */
    private boolean accessibleEntrance;
    private boolean accessibleToilet;

    public Place() {}

    public Place(String name, String category, double latitude, double longitude,
                 boolean accessibleEntrance, boolean accessibleToilet) {
        this.name = name;
        this.category = category;
        this.latitude = latitude;
        this.longitude = longitude;
        this.accessibleEntrance = accessibleEntrance;
        this.accessibleToilet = accessibleToilet;
    }

    public Long getId() { return id; }
    /** For tests / manual graph construction; JPA normally assigns the id. */
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isAccessibleEntrance() { return accessibleEntrance; }
    public boolean isAccessibleToilet() { return accessibleToilet; }
}
