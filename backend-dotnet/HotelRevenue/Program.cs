using HotelRevenue.Data;
using HotelRevenue.Models;
using HotelRevenue.Services;
using System.Text.Json.Serialization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddDbContext<RevenueDbContext>(o =>
    o.UseNpgsql(builder.Configuration.GetConnectionString("Revenue")));
builder.Services.AddSingleton<PricingService>();
builder.Services.AddScoped<RevenueStore>();
builder.Services.ConfigureHttpJsonOptions(o =>
    o.SerializerOptions.Converters.Add(new JsonStringEnumConverter()));

var app = builder.Build();

// Przy starcie tworzy bazę hotel_revenue i tabelę booking, jeśli jeszcze ich nie ma.
// Kilka prób, bo PostgreSQL może jeszcze wstawać.
for (var attempt = 1; ; attempt++)
{
    try
    {
        using var scope = app.Services.CreateScope();
        scope.ServiceProvider.GetRequiredService<RevenueDbContext>().Database.EnsureCreated();
        break;
    }
    catch (Exception e) when (attempt < 10)
    {
        app.Logger.LogWarning("Baza niedostępna (próba {Attempt}): {Message}", attempt, e.Message);
        Thread.Sleep(2000);
    }
}

app.MapGet("/", () => "HotelRevenue API działa");

// ---------- Ceny dynamiczne ----------
// GET /pricing/quote?basePrice=320&from=2026-11-06&to=2026-11-09
app.MapGet("/pricing/quote", (
    [FromQuery] decimal basePrice,
    [FromQuery(Name = "from")] DateOnly fromDate,
    [FromQuery(Name = "to")] DateOnly toDate,
    PricingService pricing) =>
{
    if (basePrice <= 0)
        return Results.BadRequest(new { error = "basePrice musi być większe od 0" });
    if (toDate <= fromDate)
        return Results.BadRequest(new { error = "Data 'to' musi być późniejsza niż 'from'" });

    return Results.Ok(pricing.Quote(basePrice, fromDate, toDate));
});

// ---------- Przychody ----------
app.MapPost("/revenue/bookings", (BookingRequest req, RevenueStore store) =>
{
    if (req.CheckOut <= req.CheckIn)
        return Results.BadRequest(new { error = "CheckOut musi być późniejszy niż CheckIn" });

    var booking = store.Register(req);
    return Results.Created($"/revenue/bookings/{booking.ReservationId}", booking);
});

app.MapPatch("/revenue/bookings/{reservationId:long}/cancel", (long reservationId, RevenueStore store) =>
{
    var booking = store.Cancel(reservationId);
    return booking is null
        ? Results.NotFound(new { error = $"Rezerwacja {reservationId} nie jest zarejestrowana" })
        : Results.Ok(booking);
});

app.MapGet("/revenue/bookings", (RevenueStore store) => store.All());

// GET /revenue/reports/daily?date=2026-11-10&totalRooms=5
app.MapGet("/revenue/reports/daily", (
    [FromQuery] DateOnly? date,
    [FromQuery] int? totalRooms,
    RevenueStore store) =>
{
    var day = date ?? DateOnly.FromDateTime(DateTime.Today);
    return Results.Ok(store.Daily(day, totalRooms));
});

app.Run();
