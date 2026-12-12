package com.example.backend_spring.service;

import com.example.backend_spring.client.RevenueClient;
import com.example.backend_spring.dto.CreateReservationRequest;
import com.example.backend_spring.dto.ReservationDto;
import com.example.backend_spring.exception.ConflictException;
import com.example.backend_spring.exception.NotFoundException;
import com.example.backend_spring.mapper.ReservationMapper;
import com.example.backend_spring.model.Guest;
import com.example.backend_spring.model.Reservation;
import com.example.backend_spring.model.ReservationStatus;
import com.example.backend_spring.model.Room;
import com.example.backend_spring.repository.GuestRepository;
import com.example.backend_spring.repository.ReservationRepository;
import com.example.backend_spring.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ReservationService {

    private final ReservationRepository reservations;
    private final RoomRepository rooms;
    private final GuestRepository guests;
    private final RevenueClient revenueClient;
    private final ReservationMapper mapper;

    public ReservationService(ReservationRepository reservations, RoomRepository rooms,
                              GuestRepository guests, RevenueClient revenueClient,
                              ReservationMapper mapper) {
        this.reservations = reservations;
        this.rooms = rooms;
        this.guests = guests;
        this.revenueClient = revenueClient;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> findAll() {
        return reservations.findAllByOrderByCheckInDesc().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ReservationDto findById(Long id) {
        return mapper.toDto(get(id));
    }

    public ReservationDto create(CreateReservationRequest req) {
        if (!req.checkOut().isAfter(req.checkIn())) {
            throw new IllegalArgumentException("Data wymeldowania musi być późniejsza niż data zameldowania");
        }

        Room room = rooms.findById(req.roomId())
                .orElseThrow(() -> new NotFoundException("Pokój " + req.roomId() + " nie istnieje"));

        if (reservations.existsOverlapping(room.getId(), req.checkIn(), req.checkOut(),
                ReservationStatus.CANCELLED)) {
            throw new ConflictException("Pokój " + room.getNumber() + " jest zajęty w tym terminie");
        }

        // Gość rozpoznawany po e-mailu; jeśli go nie ma, tworzymy nowego
        Guest guest = guests.findByEmail(req.email())
                .orElseGet(() -> guests.save(mapper.toGuest(req)));

        Reservation reservation = mapper.toEntity(req, room, guest);

        // Cena dynamiczna z serwisu .NET
        reservation.setTotalPrice(revenueClient.quoteTotal(
                room.getCategory().getBasePrice(), req.checkIn(), req.checkOut()));

        Reservation saved = reservations.save(reservation);

        // Zgłoszenie rezerwacji do systemu przychodów (.NET)
        revenueClient.registerBooking(saved.getId(), room.getNumber(), room.getCategory().getName(),
                saved.getCheckIn(), saved.getCheckOut(), saved.getTotalPrice());

        return mapper.toDto(saved);
    }

    public ReservationDto cancel(Long id) {
        Reservation r = get(id);
        requireStatus(r, ReservationStatus.BOOKED, "anulować");
        r.setStatus(ReservationStatus.CANCELLED);
        revenueClient.cancelBooking(r.getId());
        return mapper.toDto(r);
    }

    public ReservationDto checkIn(Long id) {
        Reservation r = get(id);
        requireStatus(r, ReservationStatus.BOOKED, "zameldować");
        r.setStatus(ReservationStatus.CHECKED_IN);
        return mapper.toDto(r);
    }

    public ReservationDto checkOut(Long id) {
        Reservation r = get(id);
        requireStatus(r, ReservationStatus.CHECKED_IN, "wymeldować");
        r.setStatus(ReservationStatus.CHECKED_OUT);
        return mapper.toDto(r);
    }

    private Reservation get(Long id) {
        return reservations.findById(id)
                .orElseThrow(() -> new NotFoundException("Rezerwacja " + id + " nie istnieje"));
    }

    private void requireStatus(Reservation r, ReservationStatus expected, String action) {
        if (r.getStatus() != expected) {
            throw new ConflictException("Nie można " + action + " rezerwacji o statusie " + r.getStatus());
        }
    }
}
