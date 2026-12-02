package com.example.demo.controller;

import com.example.demo.entity.DeviceToken;
import com.example.demo.repository.DeviceTokenRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FirebaseController {

    private final DeviceTokenRepository tokens;

    public FirebaseController(DeviceTokenRepository tokens) {
        this.tokens = tokens;
    }

    @PostMapping("/devices")
    public void register(@RequestBody Map<String, String> body, Principal me) {
        String t = body.get("token");
        if (t == null || t.isBlank()) return;
        try {
            DeviceToken d = tokens.findByToken(t).orElseGet(DeviceToken::new);
            d.setToken(t);
            d.setUsername(me.getName());   // reassigns if another user logs in on this device
            tokens.save(d);
        } catch (DataIntegrityViolationException e) {
            // two requests inserted the same token at the same moment: just update the owner
            tokens.findByToken(t).ifPresent(d -> {
                d.setUsername(me.getName());
                tokens.save(d);
            });
        }
    }

    @DeleteMapping("/devices")
    @Transactional
    public void unregister(@RequestParam("token") String token) {
        tokens.deleteByToken(token);   // called on logout
    }
}