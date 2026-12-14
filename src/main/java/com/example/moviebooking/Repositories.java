package com.example.moviebooking;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

interface Movies extends JpaRepository<Movie, Long> {
    List<Movie> findByTitleContainingIgnoreCase(String title);
}

interface Theatres extends JpaRepository<Theatre, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Theatre> findLockedById(long id);
}

interface Shows extends JpaRepository<Screening, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Screening> findLockedById(long id);
    List<Screening> findByTheatreId(long theatreId);
    List<Screening> findByMovieIdOrderByStartsAt(long movieId);
}

interface Bookings extends JpaRepository<Booking, Long> {
    List<Booking> findByShowIdAndCancelledFalse(long showId);
    List<Booking> findByOwnerEmailOrderByIdDesc(String ownerEmail);
    Optional<Booking> findByIdAndOwnerEmail(long id, String ownerEmail);
}
