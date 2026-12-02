package com.example.demo.config;

import com.example.demo.handler.ChatWebSocketHandler;
import com.example.demo.service.JwtService;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ChatWebSocketHandler handler;
    private final JwtService jwt;

    public WebSocketConfig(ChatWebSocketHandler handler, JwtService jwt) {
        this.handler = handler;
        this.jwt = jwt;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry reg) {
        reg.addHandler(handler, "/ws/chat")
                .addInterceptors(new HandshakeInterceptor() {
                    @Override
                    public boolean beforeHandshake(ServerHttpRequest req, ServerHttpResponse res,
                                                   WebSocketHandler h, Map<String, Object> attrs) {
                        String auth = req.getHeaders().getFirst("Authorization");
                        if (auth == null || !auth.startsWith("Bearer ")) return false;
                        String user = jwt.validate(auth.substring(7));
                        if (user == null) return false;
                        attrs.put("username", user);
                        return true;
                    }
                    @Override public void afterHandshake(ServerHttpRequest q, ServerHttpResponse s, WebSocketHandler h, Exception e) {}
                })
                .setAllowedOrigins("*"); // restrict in production
    }
}
