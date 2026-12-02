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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Service
public class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);

    private final DeviceTokenRepository tokens;

    @Value("${firebase.key-path}")
    private String keyPath;

    public PushService(DeviceTokenRepository tokens) {
        this.tokens = tokens;
    }

    @PostConstruct
    void init() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) return;
        try (InputStream in = new FileInputStream(keyPath)) {
            FirebaseApp.initializeApp(FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(in)).build());
        }
        log.info("PUSH: Firebase initialised");
    }

    public void notifyUser(String username, String from, String content) {
        List<DeviceToken> list = tokens.findByUsername(username);
        log.info("PUSH: {} token(s) found for '{}'", list.size(), username);

        for (DeviceToken d : list) {
            try {
                com.google.firebase.messaging.Message m = com.google.firebase.messaging.Message.builder()
                        .setToken(d.getToken())
                        .putData("sender", from)          // was "from" (reserved by FCM)
                        .putData("content", content)
                        .setAndroidConfig(AndroidConfig.builder()
                                .setPriority(AndroidConfig.Priority.HIGH).build())
                        .build();

                String id = FirebaseMessaging.getInstance().send(m);
                log.info("PUSH: sent OK to '{}', id={}", username, id);

            } catch (FirebaseMessagingException e) {
                log.error("PUSH: FAILED for '{}' errorCode={} messagingCode={} msg={}",
                        username, e.getErrorCode(), e.getMessagingErrorCode(), e.getMessage());
                if (e.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    tokens.delete(d);   // dead token, clean it up
                }
            } catch (Exception e) {
                log.error("PUSH: unexpected error for '{}'", username, e);
            }
        }
    }
}