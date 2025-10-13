package com.bank.cardsystem.repository;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {

    List<Card> findByUser(User user);
    Optional<Card> findByNumberHash(String number);
    Page<Card> findByUserAndNumberContaining(User user, String numberPart, Pageable pageable);
}
