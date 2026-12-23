package com.nikipo.ardupilotoverlay.telemetry;

public record Home(double latitudeDegrees, double longitudeDegrees, double altitudeMeters) {

    private static final double EARTH_RADIUS_METERS = 6_371_000;

    /** Distance along the ground to a position, in metres. */
    public double distanceTo(double latitude, double longitude) {
        double latitudeDifference = Math.toRadians(latitude - latitudeDegrees);
        double longitudeDifference = Math.toRadians(longitude - longitudeDegrees);
        double a = Math.pow(Math.sin(latitudeDifference / 2), 2)
                + Math.cos(Math.toRadians(latitudeDegrees)) * Math.cos(Math.toRadians(latitude))
                        * Math.pow(Math.sin(longitudeDifference / 2), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(a));
    }
}