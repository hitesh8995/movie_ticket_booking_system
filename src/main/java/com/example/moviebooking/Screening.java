package com.example.moviebooking;

import jakarta.persistence.*;

@Entity
public class Screening {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public long movieId;
    public long theatreId;
    public java.time.Instant startsAt;
    public java.math.BigDecimal price;

}
