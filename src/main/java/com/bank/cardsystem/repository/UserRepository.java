package com.bank.cardsystem.repository;

import com.bank.cardsystem.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "cards")
    List<User> findAllWithCards();

    Optional<User> findByUsername(String username);
}
