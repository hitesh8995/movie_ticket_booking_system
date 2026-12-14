package com.example.moviebooking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    public record Request(@Positive long showId, @NotBlank @Size(max=80) String customer,
                          @NotEmpty @Size(max=20) List<@NotNull @Positive Integer> seats) {}

    @GetMapping("/shows/{id}/seats")
    public List<Integer> seats(@PathVariable long id) {
        return service.available(id);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Booking book(@Valid @RequestBody Request request) {
        return service.book(request);
    }

    @GetMapping("/bookings/{id}")
    public Booking ticket(@PathVariable long id) {
        return service.ticket(id);
    }

    @GetMapping("/bookings")
    public List<Booking> history(@RequestParam String customer) {
        return service.history(customer);
    }

    @PatchMapping("/bookings/{id}/cancel")
    public Booking cancel(@PathVariable long id) {
        return service.cancel(id);
    }
}
