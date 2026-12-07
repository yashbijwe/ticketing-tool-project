package com.sumpositive.user.repository;

import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Optional<User> findByEmailIgnoreCaseAndOrganizationId(String email, UUID organizationId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByIdAndOrganizationId(UUID id, UUID organizationId);

    long countByOrganizationIdAndStatus(UUID organizationId, UserStatus status);

    List<User> findAllByOrganizationIdAndStatusOrderByFullNameAsc(UUID organizationId, UserStatus status);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.department LEFT JOIN FETCH u.organization WHERE u.id = :id AND u.organization.id = :orgId")
    Optional<User> findByIdAndOrganizationIdWithDetails(@Param("id") UUID id, @Param("orgId") UUID orgId);
}