package com.example.demo.controller;

import com.example.demo.entity.AppUsers;
import com.example.demo.entity.ChatMessage;
import com.example.demo.repository.AppUsersRepository;
import com.example.demo.repository.ChatMessageRepository;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ChatRestController {

    private final AppUsersRepository users;
    private final ChatMessageRepository messages;

    public ChatRestController(AppUsersRepository users, ChatMessageRepository messages) {
        this.users = users;
        this.messages = messages;
    }
    // constructor omitted

    @GetMapping("/users")
    public List<String> search(@RequestParam(defaultValue = "") String q, Principal me) {
        return users.findByUsernameContainingIgnoreCase(q).stream()
                .map(AppUsers::getUsername).filter(u -> !u.equals(me.getName())).toList();
    }

    @GetMapping("/messages/{other}")
    public List<ChatMessage> history(@PathVariable String other, Principal me) {
        return messages.conversation(me.getName(), other);
    }
}
