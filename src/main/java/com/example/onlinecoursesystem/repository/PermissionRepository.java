package com.example.onlinecoursesystem.repository;

import com.example.onlinecoursesystem.domain.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, Long> {
}
