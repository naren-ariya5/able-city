package com.naren.ablecity.dto;

import com.naren.ablecity.model.Place;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request/response payloads. Records keep DTOs immutable and boilerplate-free. */
public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 40) String username,
            @NotBlank @Size(min = 6, max = 72) String password,
            String displayName) {}

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {}

    public record AuthResponse(String token, String username, String displayName) {}

    public record PlaceResponse(Long id, String name, String category,
                                double latitude, double longitude,
                                boolean accessibleEntrance, boolean accessibleToilet) {
        public static PlaceResponse from(Place p) {
            return new PlaceResponse(p.getId(), p.getName(), p.getCategory(),
                    p.getLatitude(), p.getLongitude(),
                    p.isAccessibleEntrance(), p.isAccessibleToilet());
        }
    }

    public record RouteRequest(Long fromPlaceId, Long toPlaceId, boolean wheelchairMode) {}

    public record LegResponse(String from, String to, double distanceMeters,
                              double slopePercent, int steps, String surface,
                              boolean hasRamp, String note) {}

    public record RouteResponse(List<String> path, List<LegResponse> legs,
                                double totalDistanceMeters, int accessibilityScore,
                                boolean wheelchairMode, String summary) {}
}
