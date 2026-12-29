package com.naren.ablecity.controller;

import com.naren.ablecity.dto.Dtos.PlaceResponse;
import com.naren.ablecity.repository.PlaceRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/places")
public class PlaceController {

    private final PlaceRepository places;

    public PlaceController(PlaceRepository places) {
        this.places = places;
    }

    /** All places; ?accessibleOnly=true filters to step-free entrances. */
    @GetMapping
    public List<PlaceResponse> list(@RequestParam(defaultValue = "false") boolean accessibleOnly) {
        return places.findAll().stream()
                .filter(p -> !accessibleOnly || p.isAccessibleEntrance())
                .map(PlaceResponse::from)
                .toList();
    }
}
