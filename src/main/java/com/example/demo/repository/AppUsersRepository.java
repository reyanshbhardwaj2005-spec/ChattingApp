package com.example.demo.repository;

import com.example.demo.entity.AppUsers;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUsersRepository extends JpaRepository<AppUsers, Long> {

    Optional<AppUsers> findByUsername(String username);
    List<AppUsers> findByUsernameContainingIgnoreCase(String q);
}