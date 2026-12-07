package com.sumpositive.ticket.repository;

import com.sumpositive.ticket.entity.TicketWatcher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketWatcherRepository extends JpaRepository<TicketWatcher, UUID> {

    boolean existsByTicketIdAndUserId(UUID ticketId, UUID userId);

    Optional<TicketWatcher> findByTicketIdAndUserId(UUID ticketId, UUID userId);

    long countByTicketId(UUID ticketId);

    @Query("""
            SELECT w FROM TicketWatcher w
            JOIN FETCH w.user
            WHERE w.ticket.id = :ticketId
            ORDER BY w.watchedAt ASC
            """)
    List<TicketWatcher> findAllByTicketIdWithUser(@Param("ticketId") UUID ticketId);

    void deleteByTicketIdAndUserId(UUID ticketId, UUID userId);
}