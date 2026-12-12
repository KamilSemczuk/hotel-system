package com.example.backend_spring.mapper;

import com.example.backend_spring.dto.RoomDto;
import com.example.backend_spring.dto.RoomRequest;
import com.example.backend_spring.model.Amenity;
import com.example.backend_spring.model.Category;
import com.example.backend_spring.model.Room;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

// Encja Room <-> DTO. Tylko przepisuje pola: kategorię i udogodnienia pobiera z bazy serwis.
@Component
public class RoomMapper {

    public RoomDto toDto(Room room) {
        return toDto(room, null);
    }

    // totalPrice – cena za pobyt wyliczona przez .NET (tylko w /available)
    public RoomDto toDto(Room room, BigDecimal totalPrice) {
        return new RoomDto(
                room.getId(),
                room.getNumber(),
                room.getFloor(),
                room.getCategory().getName(),
                room.getCategory().getCapacity(),
                room.getCategory().getBasePrice(),
                room.getAmenities().stream().map(Amenity::getName).sorted().toList(),
                totalPrice
        );
    }

    public Room toEntity(RoomRequest req, Category category) {
        return new Room(req.number(), req.floor(), category);
    }

    // Nadpisanie pól przy PUT
    public void updateEntity(Room room, RoomRequest req, Category category) {
        room.setNumber(req.number());
        room.setFloor(req.floor());
        room.setCategory(category);
    }
}
