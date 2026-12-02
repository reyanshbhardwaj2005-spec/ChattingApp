package com.example.demo.controller;

import com.example.demo.dto.AuthRequest;
import com.example.demo.dto.AuthResponse;
import com.example.demo.entity.AppUsers;
import com.example.demo.repository.AppUsersRepository;
import com.example.demo.service.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    //postgresql://chattingapp_user:FKOVgoSJWP51rsrOR7QfYqq5iv4wV75M@dpg-dc86de68bjmc73cjhjk0-a.singapore-postgres.render.com/chattingapp

    private final AppUsersRepository users;
    private final PasswordEncoder enc;
    private final JwtService jwt;

    public AuthController(AppUsersRepository users, PasswordEncoder enc, JwtService jwt) {
        this.users = users;
        this.enc = enc;
        this.jwt = jwt;
    }
    // constructor omitted for brevity

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest r) {
        if (r.username == null || r.username.isBlank() || r.password == null || r.password.length() < 6)
            return ResponseEntity.badRequest().body("Invalid username or password (min 6 chars)");
        if (users.findByUsername(r.username).isPresent())
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Username taken");
        AppUsers u = new AppUsers();
        u.setUsername(r.username);
        u.setPasswordHash(enc.encode(r.password));
        users.save(u);
        return ResponseEntity.ok(new AuthResponse(jwt.generate(u.getUsername()), u.getUsername()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest r) {
        return users.findByUsername(r.username)
                .filter(u -> enc.matches(r.password, u.getPasswordHash()))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(new AuthResponse(jwt.generate(u.getUsername()), u.getUsername())))
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Bad credentials"));
    }
}
