package com.sumpositive.ticket.repository;

import com.sumpositive.ticket.entity.TicketAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, UUID> {

    @Query("""
            SELECT a FROM TicketAttachment a
            JOIN FETCH a.uploadedBy
            WHERE a.ticket.id = :ticketId
            ORDER BY a.createdAt ASC
            """)
    List<TicketAttachment> findAllByTicketIdWithUploader(@Param("ticketId") UUID ticketId);

    Optional<TicketAttachment> findByIdAndTicketId(UUID id, UUID ticketId);

    long countByTicketId(UUID ticketId);

    @Query("""
            SELECT a.ticket.id, COUNT(a)
            FROM TicketAttachment a
            WHERE a.ticket.id IN :ticketIds
            GROUP BY a.ticket.id
            """)
    List<Object[]> countAttachmentsByTicketIds(@Param("ticketIds") Collection<UUID> ticketIds);
}