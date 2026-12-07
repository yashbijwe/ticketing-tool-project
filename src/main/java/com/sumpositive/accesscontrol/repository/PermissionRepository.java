package com.sumpositive.accesscontrol.repository;

import com.sumpositive.accesscontrol.entity.Permission;
import com.sumpositive.common.enums.RoleScope;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByCode(String code);

    List<Permission> findAllByCodeIn(Collection<String> codes);

    List<Permission> findAllByApplicableScopeOrderByCategoryAscCodeAsc(RoleScope applicableScope);

    List<Permission> findAllByOrderByCategoryAscCodeAsc();

    boolean existsByCode(String code);
}