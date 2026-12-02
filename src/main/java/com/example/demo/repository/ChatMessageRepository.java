package com.example.demo.repository;

import com.example.demo.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
        select m from ChatMessage m
        where (m.sender = :a and m.recipient = :b) or (m.sender = :b and m.recipient = :a)
        order by m.timestamp asc""")
    List<ChatMessage> conversation(@Param("a") String a, @Param("b") String b);
}