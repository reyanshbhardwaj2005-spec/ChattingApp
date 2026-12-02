package com.example.demo.handler;

import com.example.demo.dto.IncomingMessage;
import com.example.demo.dto.OutgoingMessage;
import com.example.demo.entity.ChatMessage;
import com.example.demo.repository.AppUsersRepository;
import com.example.demo.repository.ChatMessageRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {
        private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();
        private final ObjectMapper mapper;
        private final ChatMessageRepository messages;
        private final AppUsersRepository users;

    public ChatWebSocketHandler(ObjectMapper mapper, ChatMessageRepository messages, AppUsersRepository users) {
        this.mapper = mapper;
        this.messages = messages;
        this.users = users;
    }
    // constructor omitted (mapper from Spring: register JavaTimeModule is automatic in Boot)

        @Override
        public void afterConnectionEstablished(WebSocketSession s) {
            sessions.computeIfAbsent(user(s), k -> ConcurrentHashMap.newKeySet()).add(s);
        }

        @Override
        public void afterConnectionClosed(WebSocketSession s, CloseStatus st) {
            Set<WebSocketSession> set = sessions.get(user(s));
            if (set != null) { set.remove(s); if (set.isEmpty()) sessions.remove(user(s)); }
        }

        @Override
        protected void handleTextMessage(WebSocketSession s, TextMessage text) throws IOException {
            IncomingMessage in = mapper.readValue(text.getPayload(), IncomingMessage.class);
            String from = user(s);
            if (in.to == null || in.content == null || in.content.isBlank()
                    || users.findByUsername(in.to).isEmpty()) return;

            ChatMessage m = new ChatMessage();
            m.setSender(from); m.setRecipient(in.to); m.setContent(in.content);
            m = messages.save(m);

            String json = mapper.writeValueAsString(
                    new OutgoingMessage(m.getId(), from, in.to, m.getContent(), m.getTimestamp()));
            push(in.to, json);
            push(from, json); // echo to sender (all their devices)
        }

        private void push(String username, String json) {
            for (WebSocketSession ws : sessions.getOrDefault(username, Set.of())) {
                synchronized (ws) { // WebSocketSession isn't thread-safe for sends
                    try { if (ws.isOpen()) ws.sendMessage(new TextMessage(json)); } catch (IOException ignored) {}
                }
            }
        }
        private String user(WebSocketSession s) { return (String) s.getAttributes().get("username"); }
    }

