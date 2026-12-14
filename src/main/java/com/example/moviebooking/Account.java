package com.example.moviebooking;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
class Account {
    @Id String email;
    @Column(nullable=false) String passwordHash;
    @Version Long version;

    protected Account() {}
    Account(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }
}

interface Accounts extends JpaRepository<Account,String> {}
