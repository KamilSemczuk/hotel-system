package com.example.backend_spring.mapper;

import com.example.backend_spring.dto.AmenityDto;
import com.example.backend_spring.dto.AmenityRequest;
import com.example.backend_spring.model.Amenity;
import org.springframework.stereotype.Component;

@Component
public class AmenityMapper implements EntityMapper<Amenity, AmenityRequest, AmenityDto> {

    @Override
    public AmenityDto toDto(Amenity a) {
        return new AmenityDto(a.getId(), a.getName());
    }

    @Override
    public Amenity toEntity(AmenityRequest req) {
        return new Amenity(req.name());
    }

    @Override
    public void updateEntity(Amenity a, AmenityRequest req) {
        a.setName(req.name());
    }
}
