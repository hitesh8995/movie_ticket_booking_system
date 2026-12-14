package com.example.moviebooking;

import jakarta.persistence.*;

@Entity
public class Theatre {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name;
    public String city;
    public int capacity;

}
