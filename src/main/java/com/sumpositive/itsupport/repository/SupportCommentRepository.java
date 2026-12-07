package com.sumpositive.itsupport.repository;

import com.sumpositive.itsupport.entity.SupportComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface SupportCommentRepository extends JpaRepository<SupportComment, UUID> {

    @Query("""
            SELECT sc FROM SupportComment sc
            JOIN FETCH sc.author
            WHERE sc.supportRequest.id = :requestId
            ORDER BY sc.createdAt ASC
            """)
    List<SupportComment> findAllBySupportRequestIdWithAuthor(@Param("requestId") UUID requestId);

    long countBySupportRequestId(UUID requestId);

    @Query("""
            SELECT sc.supportRequest.id, COUNT(sc)
            FROM SupportComment sc
            WHERE sc.supportRequest.id IN :requestIds
            GROUP BY sc.supportRequest.id
            """)
    List<Object[]> countCommentsByRequestIds(@Param("requestIds") Collection<UUID> requestIds);
}