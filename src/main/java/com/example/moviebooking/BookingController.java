package com.example.moviebooking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    public record Request(@Positive long showId,
                          @NotEmpty @Size(max=20) List<@NotNull @Positive Integer> seats) {}

    @GetMapping("/shows/{id}/seats")
    public List<Integer> seats(@PathVariable long id) {
        return service.available(id);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Booking book(@Valid @RequestBody Request request, Principal user) {
        return service.book(request, user.getName());
    }

    @GetMapping("/bookings/{id}")
    public Booking ticket(@PathVariable long id, Principal user) {
        return service.ticket(id, user.getName());
    }

    @GetMapping("/bookings")
    public List<Booking> history(Principal user) {
        return service.history(user.getName());
    }

    @PatchMapping("/bookings/{id}/cancel")
    public Booking cancel(@PathVariable long id, Principal user) {
        return service.cancel(id, user.getName());
    }
}
