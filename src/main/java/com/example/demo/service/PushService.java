package com.example.demo.service;

import com.example.demo.entity.DeviceToken;
import com.example.demo.repository.DeviceTokenRepository;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@Service
public class PushService {
    private final DeviceTokenRepository tokens;

    public PushService(DeviceTokenRepository tokens) {
        this.tokens = tokens;
    }

    @Value("${firebase.key-path}")
    private String keyPath;

    @PostConstruct
    void init() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) return;
        try (InputStream in = new FileInputStream(keyPath)) {
            FirebaseApp.initializeApp(FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(in)).build());
        }
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PushService.class);

    public void notifyUser(String username, String from, String content) {
        java.util.List<DeviceToken> list = tokens.findByUsername(username);
        log.info("PUSH: {} token(s) found for '{}'", list.size(), username);

        for (DeviceToken d : list) {
            try {
                com.google.firebase.messaging.Message m = com.google.firebase.messaging.Message.builder()
                        .setToken(d.getToken())
                        .putData("from", from)
                        .putData("content", content)
                        .setAndroidConfig(AndroidConfig.builder()
                                .setPriority(AndroidConfig.Priority.HIGH).build())
                        .build();
                String id = FirebaseMessaging.getInstance().send(m);
                log.info("PUSH: sent OK, id={}", id);
            } catch (FirebaseMessagingException e) {
                log.error("PUSH: FAILED errorCode={} messagingCode={} msg={}",
                        e.getErrorCode(), e.getMessagingErrorCode(), e.getMessage());
                if (e.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    tokens.delete(d);
                }
            } catch (Exception e) {
                log.error("PUSH: unexpected error", e);
            }
        }
    }
}