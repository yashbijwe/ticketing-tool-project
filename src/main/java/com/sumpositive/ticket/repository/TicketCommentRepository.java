package com.sumpositive.ticket.repository;

import com.sumpositive.ticket.entity.TicketComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketCommentRepository extends JpaRepository<TicketComment, UUID> {

    @Query("""
            SELECT c FROM TicketComment c
            JOIN FETCH c.author
            WHERE c.ticket.id = :ticketId
            ORDER BY c.createdAt ASC
            """)
    List<TicketComment> findAllByTicketIdWithAuthor(@Param("ticketId") UUID ticketId);

    Optional<TicketComment> findByIdAndTicketId(UUID id, UUID ticketId);

    long countByTicketId(UUID ticketId);

    @Query("""
            SELECT c.ticket.id, COUNT(c)
            FROM TicketComment c
            WHERE c.ticket.id IN :ticketIds
            GROUP BY c.ticket.id
            """)
    List<Object[]> countCommentsByTicketIds(@Param("ticketIds") Collection<UUID> ticketIds);
}