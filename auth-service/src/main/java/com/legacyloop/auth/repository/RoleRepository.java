package com.legacyloop.auth.repository;

import com.legacyloop.auth.entity.RoleEntity;
import com.legacyloop.common.enums.Role;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    @EntityGraph(attributePaths = {"permissions"})
    Optional<RoleEntity> findByName(Role name);
}
