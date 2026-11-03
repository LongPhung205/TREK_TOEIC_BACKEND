package com.phungvanlong.trektoeic.account.repository;

import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Integer> {
    Optional<Role> findByRoleCode(RoleType roleCode);
}

