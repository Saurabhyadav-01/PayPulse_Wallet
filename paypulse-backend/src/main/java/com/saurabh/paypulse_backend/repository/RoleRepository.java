package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.Role;
import com.saurabh.paypulse_backend.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, Long> {

     Optional<Role> findByName(RoleName roleName);



}
