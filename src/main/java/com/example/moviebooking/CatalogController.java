package com.example.moviebooking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import static com.example.moviebooking.ApiErrors.*;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final Movies movies;
    private final Theatres theatres;
    private final Shows shows;

    public CatalogController(Movies movies, Theatres theatres, Shows shows) {
        this.movies = movies;
        this.theatres = theatres;
        this.shows = shows;
    }

    public record MovieInput(@NotBlank @Size(max=150) String title,
                             @NotBlank @Size(max=60) String language,
                             @Min(1) @Max(600) int durationMinutes) {}

    public record TheatreInput(@NotBlank @Size(max=150) String name,
                               @NotBlank @Size(max=100) String city,
                               @Min(1) @Max(2000) int capacity) {}

    public record ShowInput(@Positive long movieId, @Positive long theatreId,
                            @NotNull @Future Instant startsAt,
                            @NotNull @Positive @Digits(integer=8, fraction=2) BigDecimal price) {}

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public Movie addMovie(@Valid @RequestBody MovieInput input) {
        Movie movie = new Movie();
        movie.title = input.title().trim();
        movie.language = input.language().trim();
        movie.durationMinutes = input.durationMinutes();
        return movies.save(movie);
    }

    @GetMapping("/movies")
    public List<Movie> search(@RequestParam(defaultValue="") String title) {
        return movies.findByTitleContainingIgnoreCase(title.trim());
    }

    @GetMapping("/movies/{id}")
    public Movie movie(@PathVariable long id) {
        return movies.findById(id).orElseThrow(() -> missing("Movie"));
    }

    @PostMapping("/theatres")
    @ResponseStatus(HttpStatus.CREATED)
    public Theatre addTheatre(@Valid @RequestBody TheatreInput input) {
        Theatre theatre = new Theatre();
        theatre.name = input.name().trim();
        theatre.city = input.city().trim();
        theatre.capacity = input.capacity();
        return theatres.save(theatre);
    }

    @GetMapping("/theatres")
    public List<Theatre> theatres() {
        return theatres.findAll();
    }

    @PostMapping("/shows")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Screening schedule(@Valid @RequestBody ShowInput input) {
        Movie film = movie(input.movieId());
        Theatre hall = theatres.findLockedById(input.theatreId())
                .orElseThrow(() -> missing("Theatre"));
        Instant end = input.startsAt().plusSeconds(60L * film.durationMinutes);
        for (Screening other : shows.findByTheatreId(hall.id)) {
            Instant otherEnd = other.startsAt.plusSeconds(60L * movie(other.movieId).durationMinutes);
            if (input.startsAt().isBefore(otherEnd) && other.startsAt.isBefore(end)) {
                throw conflict("Theatre already has a show during this time");
            }
        }
        Screening show = new Screening();
        show.movieId = film.id;
        show.theatreId = hall.id;
        show.startsAt = input.startsAt();
        show.price = input.price();
        return shows.save(show);
    }

    @GetMapping("/shows")
    public List<Screening> shows(@RequestParam(required=false) Long movieId) {
        return movieId == null ? shows.findAll() : shows.findByMovieIdOrderByStartsAt(movieId);
    }
}
