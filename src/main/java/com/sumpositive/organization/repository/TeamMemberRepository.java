package com.sumpositive.organization.repository;

import com.sumpositive.organization.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, UUID> {

    List<TeamMember> findAllByTeamId(UUID teamId);

    Optional<TeamMember> findByTeamIdAndUserId(UUID teamId, UUID userId);

    boolean existsByTeamIdAndUserId(UUID teamId, UUID userId);

    void deleteByTeamIdAndUserId(UUID teamId, UUID userId);

    long countByTeamId(UUID teamId);

    @Query("SELECT COUNT(DISTINCT tm.user.id) FROM TeamMember tm WHERE tm.team.department.id = :departmentId")
    long countDistinctMembersByDepartmentId(@Param("departmentId") UUID departmentId);
    
    @Query("""
            SELECT tm FROM TeamMember tm
            JOIN FETCH tm.team t
            WHERE tm.user.id = :userId
            ORDER BY t.name ASC
            """)
    List<TeamMember> findAllByUserIdWithTeam(@Param("userId") UUID userId);
}