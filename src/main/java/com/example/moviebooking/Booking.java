package com.example.moviebooking;

import jakarta.persistence.*;

@Entity
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public long showId;
    public String customer;
    @com.fasterxml.jackson.annotation.JsonIgnore
    public String ownerEmail;
    public java.math.BigDecimal total;
    public boolean cancelled;
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "position_index")
    public java.util.List<Integer> seats = new java.util.ArrayList<>();
}
