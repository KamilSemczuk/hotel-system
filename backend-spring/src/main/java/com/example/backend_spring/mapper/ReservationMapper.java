package com.example.backend_spring.mapper;

import com.example.backend_spring.dto.CreateReservationRequest;
import com.example.backend_spring.dto.ReservationDto;
import com.example.backend_spring.model.Guest;
import com.example.backend_spring.model.Reservation;
import com.example.backend_spring.model.Room;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

// Encja Reservation <-> DTO. Tylko przepisuje pola: pokój i gościa pobiera z bazy serwis.
@Component
public class ReservationMapper {

    public ReservationDto toDto(Reservation r) {
        return new ReservationDto(
                r.getId(),
                r.getRoom().getId(),
                r.getRoom().getNumber(),
                r.getRoom().getCategory().getName(),
                r.getGuest().getId(),
                r.getGuest().getFirstName() + " " + r.getGuest().getLastName(),
                r.getGuest().getEmail(),
                r.getCheckIn(),
                r.getCheckOut(),
                ChronoUnit.DAYS.between(r.getCheckIn(), r.getCheckOut()),
                r.getStatus(),
                r.getTotalPrice(),
                r.getCreatedAt()
        );
    }

    public Reservation toEntity(CreateReservationRequest req, Room room, Guest guest) {
        return new Reservation(room, guest, req.checkIn(), req.checkOut());
    }

    // Nowy gość z danych podanych w formularzu rezerwacji
    public Guest toGuest(CreateReservationRequest req) {
        return new Guest(req.firstName(), req.lastName(), req.email(), req.phone());
    }
}
