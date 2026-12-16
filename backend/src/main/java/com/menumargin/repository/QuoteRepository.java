package com.menumargin.repository;

import com.menumargin.domain.Quote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, Long> {
    Optional<Quote> findByIdAndStoreId(Long id, Long storeId);
}
