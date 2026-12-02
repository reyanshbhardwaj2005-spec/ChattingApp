package com.example.demo.controller;

import com.example.demo.entity.DeviceToken;
import com.example.demo.repository.DeviceTokenRepository;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;

@RestController
@RequestMapping("/api")
public class FirebaseController {

    private final DeviceTokenRepository token;

    public FirebaseController(DeviceTokenRepository token) {
        this.token = token;
    }

//    @PostMapping("/devices")
//    public void register(@RequestBody Map<String, String> body, Principal me) {
//        String t = body.get("token");
//        DeviceToken d = token.findByToken(t).orElseGet(DeviceToken::new);
//        d.setToken(t);
//        d.setUsername(me.getName()); // reassigns if another user logged in on this device
//        token.save(d);
//    }


    @PostMapping("/devices")
    public void register(@RequestBody Map<String, String> body, Principal me) {
        String t = body.get("token");
        if (t == null || t.isBlank()) return;
        try {
            DeviceToken d = token.findByToken(t).orElseGet(DeviceToken::new);
            d.setToken(t);
            d.setUsername(me.getName());
            token.save(d);
        } catch (DataIntegrityViolationException e) {
            // two requests inserted the same token at the same moment; just update the owner
            token.findByToken(t).ifPresent(d -> {
                d.setUsername(me.getName());
                token.save(d);
            });
        }
    }

    @DeleteMapping("/devices")
    @Transactional
    public void unregister(@RequestParam String Token) {
        token.deleteByToken(Token); // call on logout
    }
}