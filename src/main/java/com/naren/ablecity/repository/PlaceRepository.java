package com.naren.ablecity.repository;

import com.naren.ablecity.model.Place;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaceRepository extends JpaRepository<Place, Long> {
}
