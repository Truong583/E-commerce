package com.myapp.myapp.repository;

import java.util.List;
import java.util.Optional;

import com.myapp.myapp.model.PaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentEventRepository extends JpaRepository<PaymentEvent, Long> {
    Optional<PaymentEvent> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    long countByEventId(String eventId);

    void deleteByOrderIdIn(List<Long> orderIds);
}

