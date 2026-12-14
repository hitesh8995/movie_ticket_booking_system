package com.example.moviebooking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static com.example.moviebooking.ApiErrors.*;

@Service
public class BookingService {
    private final Shows shows;
    private final Theatres theatres;
    private final Bookings bookings;

    public BookingService(Shows shows, Theatres theatres, Bookings bookings) {
        this.shows = shows;
        this.theatres = theatres;
        this.bookings = bookings;
    }

    private Set<Integer> taken(long showId) {
        Set<Integer> occupied = new HashSet<>();
        for (Booking booking : bookings.findByShowIdAndCancelledFalse(showId)) {
            occupied.addAll(booking.seats);
        }
        return occupied;
    }

    private int capacity(Screening show) {
        return theatres.findById(show.theatreId).orElseThrow(() -> missing("Theatre")).capacity;
    }

    @Transactional(readOnly=true)
    public List<Integer> available(long showId) {
        Screening show = shows.findById(showId).orElseThrow(() -> missing("Show"));
        if (!show.startsAt.isAfter(Instant.now())) return List.of();
        Set<Integer> occupied = taken(showId);
        return IntStream.rangeClosed(1, capacity(show))
                .filter(number -> !occupied.contains(number)).boxed().toList();
    }

    // Serialize seat changes for one show, while other shows remain independent.
    private Screening lockUpcoming(long showId) {
        Screening show = shows.findLockedById(showId).orElseThrow(() -> missing("Show"));
        if (!show.startsAt.isAfter(Instant.now())) throw conflict("Show has started");
        return show;
    }

    @Transactional
    public Booking book(BookingController.Request input, String owner) {
        Screening show = lockUpcoming(input.showId());
        int limit = capacity(show);
        List<Integer> seats = input.seats();
        if (new HashSet<>(seats).size() != seats.size() || Collections.max(seats) > limit) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate or invalid seat");
        }
        if (!Collections.disjoint(seats, taken(show.id))) throw conflict("Seat already booked");
        Booking booking = new Booking();
        booking.showId = show.id;
        booking.customer = owner;
        booking.ownerEmail = owner;
        booking.seats.addAll(seats);
        booking.total = show.price.multiply(BigDecimal.valueOf(seats.size()));
        return bookings.save(booking);
    }

    public Booking ticket(long id, String owner) {
        return bookings.findByIdAndOwnerEmail(id, owner).orElseThrow(() -> missing("Booking"));
    }

    public List<Booking> history(String customer) {
        return bookings.findByOwnerEmailOrderByIdDesc(customer.trim());
    }

    @Transactional
    public Booking cancel(long id, String owner) {
        Booking booking = ticket(id, owner);
        if (!booking.cancelled) {
            lockUpcoming(booking.showId);
            booking.cancelled = true;
        }
        return booking;
    }
}
