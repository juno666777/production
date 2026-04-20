package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
}
