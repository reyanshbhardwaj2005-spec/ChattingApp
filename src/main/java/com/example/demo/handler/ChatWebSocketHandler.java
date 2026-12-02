package com.example.demo.handler;

import com.example.demo.dto.IncomingMessage;
import com.example.demo.dto.OutgoingMessage;
import com.example.demo.entity.ChatMessage;
import com.example.demo.repository.AppUsersRepository;
import com.example.demo.repository.ChatMessageRepository;
import com.example.demo.service.PushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;
    private final ChatMessageRepository messages;
    private final AppUsersRepository users;
    private final PushService pushService;

    public ChatWebSocketHandler(ObjectMapper mapper,
                                ChatMessageRepository messages,
                                AppUsersRepository users,
                                PushService pushService) {
        this.mapper = mapper;
        this.messages = messages;
        this.users = users;
        this.pushService = pushService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession s) {
        String u = user(s);
        if (u == null) return;
        sessions.computeIfAbsent(u, k -> ConcurrentHashMap.newKeySet()).add(s);
        log.info("WS: '{}' connected", u);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus st) {
        String u = user(s);
        if (u == null) return;
        Set<WebSocketSession> set = sessions.get(u);
        if (set != null) {
            set.remove(s);
            if (set.isEmpty()) sessions.remove(u);
        }
        log.info("WS: '{}' disconnected ({})", u, st);
    }

    @Override
    protected void handleTextMessage(WebSocketSession s, TextMessage text) throws IOException {
        IncomingMessage in = mapper.readValue(text.getPayload(), IncomingMessage.class);
        String from = user(s);

        if (in.to == null || in.content == null || in.content.isBlank()
                || users.findByUsername(in.to).isEmpty()) return;

        // 1) save
        ChatMessage m = new ChatMessage();
        m.setSender(from);
        m.setRecipient(in.to);
        m.setContent(in.content);
        m = messages.save(m);

        // 2) deliver over WebSocket (recipient + echo to the sender's devices)
        String json = mapper.writeValueAsString(
                new OutgoingMessage(m.getId(), from, in.to, m.getContent(), m.getTimestamp()));
        push(in.to, json);
        push(from, json);

        // 3) always send a push. A socket that looks open may already be dead
        //    (the phone froze the app), so the app itself ignores pushes while in the foreground.
        final String to = in.to;
        final String sender = from;
        final String body = in.content;
        log.info("PUSH: notifying '{}' (socket open: {})", to, isOnline(to));
        CompletableFuture.runAsync(() -> {
            try {
                pushService.notifyUser(to, sender, body);
            } catch (Exception e) {
                log.error("PUSH: notifyUser failed", e);
            }
        });
    }

    private boolean isOnline(String username) {
        Set<WebSocketSession> set = sessions.get(username);
        if (set == null) return false;
        for (WebSocketSession ws : set) {
            if (ws.isOpen()) return true;
        }
        return false;
    }

    private void push(String username, String json) {
        for (WebSocketSession ws : sessions.getOrDefault(username, Set.of())) {
            synchronized (ws) { // WebSocketSession isn't thread-safe for sends
                try {
                    if (ws.isOpen()) ws.sendMessage(new TextMessage(json));
                } catch (IOException e) {
                    log.warn("WS: send to '{}' failed: {}", username, e.getMessage());
                }
            }
        }
    }

    private String user(WebSocketSession s) {
        return (String) s.getAttributes().get("username");
    }
}