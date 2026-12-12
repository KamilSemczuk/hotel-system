using HotelRevenue.Models;
using Microsoft.EntityFrameworkCore;

namespace HotelRevenue.Data;

// "Most" do bazy hotel_revenue (odpowiednik repozytoriów w Springu)
public class RevenueDbContext(DbContextOptions<RevenueDbContext> options) : DbContext(options)
{
    public DbSet<Booking> Bookings => Set<Booking>();

    protected override void OnModelCreating(ModelBuilder model)
    {
        model.Entity<Booking>(b =>
        {
            b.ToTable("booking");
            // Klucz to id rezerwacji ze Springa – nie generujemy własnego
            b.HasKey(x => x.ReservationId);
            b.Property(x => x.ReservationId).ValueGeneratedNever();
            b.Property(x => x.RoomNumber).HasMaxLength(20);
            b.Property(x => x.Category).HasMaxLength(100);
            b.Property(x => x.TotalPrice).HasPrecision(10, 2);
            b.Property(x => x.Status).HasConversion<string>().HasMaxLength(20);
            // Czas lokalny (DateTime.Now), więc kolumna bez strefy czasowej
            b.Property(x => x.RegisteredAt).HasColumnType("timestamp without time zone");
            b.Property(x => x.CancelledAt).HasColumnType("timestamp without time zone");
            b.Ignore(x => x.Nights);
            b.Ignore(x => x.PricePerNight);
        });
    }
}
