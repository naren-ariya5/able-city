package com.naren.ablecity.model;

/** Pathway surface. The factor is how much harder the surface is for wheels. */
public enum SurfaceType {
    SMOOTH(1.0),   // smooth pavement / asphalt
    ROUGH(1.4),    // uneven pavement
    COBBLE(1.8),   // cobblestones — vibration, hard to push on
    GRAVEL(2.5);   // loose gravel — very hard for wheelchairs

    private final double wheelchairFactor;

    SurfaceType(double wheelchairFactor) {
        this.wheelchairFactor = wheelchairFactor;
    }

    public double wheelchairFactor() {
        return wheelchairFactor;
    }
}
