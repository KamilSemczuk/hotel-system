using HotelRevenue.Data;
using HotelRevenue.Models;
using Microsoft.EntityFrameworkCore;

namespace HotelRevenue.Services;

// Rezerwacje zgłoszone przez Springa, trzymane w bazie hotel_revenue (przeżywają restart serwisu)
public class RevenueStore(RevenueDbContext db)
{
    // Ponowne zgłoszenie tej samej rezerwacji nadpisuje jej dane
    public Booking Register(BookingRequest req)
    {
        var booking = db.Bookings.Find(req.ReservationId);
        if (booking is null)
        {
            booking = new Booking { ReservationId = req.ReservationId };
            db.Bookings.Add(booking);
        }
        booking.RoomNumber = req.RoomNumber;
        booking.Category = req.Category;
        booking.CheckIn = req.CheckIn;
        booking.CheckOut = req.CheckOut;
        booking.TotalPrice = req.TotalPrice;
        booking.Status = BookingStatus.Active;
        booking.CancelledAt = null;

        db.SaveChanges();
        return booking;
    }

    public Booking? Cancel(long reservationId)
    {
        var booking = db.Bookings.Find(reservationId);
        if (booking is null)
        {
            return null;
        }
        booking.Status = BookingStatus.Cancelled;
        booking.CancelledAt = DateTime.Now;
        db.SaveChanges();
        return booking;
    }

    public IEnumerable<Booking> All() =>
        db.Bookings.AsNoTracking().OrderBy(b => b.ReservationId).ToList();

    public DailyReport Daily(DateOnly date, int? totalRooms)
    {
        // Pokoje zajęte w nocy z "date" na "date + 1"
        var staying = db.Bookings.AsNoTracking()
            .Where(b => b.Status == BookingStatus.Active && b.CheckIn <= date && date < b.CheckOut)
            .ToList();

        var occupied = staying.Count;
        var revenue = staying.Sum(b => b.PricePerNight);
        var adr = occupied > 0 ? Math.Round(revenue / occupied, 2) : 0;

        decimal? occupancy = null;
        decimal? revPar = null;
        if (totalRooms is > 0)
        {
            occupancy = Math.Round(100m * occupied / totalRooms.Value, 1);
            revPar = Math.Round(revenue / totalRooms.Value, 2);
        }

        var dayStart = date.ToDateTime(TimeOnly.MinValue);
        var dayEnd = dayStart.AddDays(1);
        var newBookings = db.Bookings.Count(b => b.RegisteredAt >= dayStart && b.RegisteredAt < dayEnd);
        var cancellations = db.Bookings.Count(b =>
            b.CancelledAt != null && b.CancelledAt >= dayStart && b.CancelledAt < dayEnd);

        return new DailyReport(date, occupied, totalRooms, occupancy, revenue, adr, revPar,
            newBookings, cancellations);
    }
}
