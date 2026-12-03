package com.example.demo;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;

import com.example.demo.entity.AppUser;
import com.example.demo.service.UserService;

@RestController
@RequestMapping("/auth")
public class UserController {

    private final UserService userService;
    private final JwtEncoder jwtEncoder;

    public UserController(UserService userService, JwtEncoder jwtEncoder) {
        this.userService = userService;
        this.jwtEncoder = jwtEncoder;
    }

    @PostMapping("/signup")
    public Map<String, Object> signup(@RequestBody AppUser user) {

        AppUser savedUser = userService.signup(user);

        return Map.of(
            "message", "Signup successful",
            "id", savedUser.getId(),
            "name", savedUser.getName(),
            "email", savedUser.getEmail(),
            "role", savedUser.getRole()
        );
    }

    @PostMapping("/login")
    public ResponseEntity<Object> login(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String password = request.get("password");

        // Kaunse login page se aaya: ADMIN ya STUDENT
        String portal = request.get("portal");

        // Verify email and password
        AppUser user = userService.login(email, password);

        boolean isAdmin = "ADMIN".equals(user.getRole());

        // Admin page pe sirf admin, student page pe sirf student
        if ("ADMIN".equals(portal) && !isAdmin) {
            return ResponseEntity.status(403).body(Map.of(
                "message",
                "This account is not an admin. Please use the student login."));
        }

        if (!"ADMIN".equals(portal) && isAdmin) {
            return ResponseEntity.status(403).body(Map.of(
                "message",
                "Admin accounts must sign in from the admin login page."));
        }

        // Set token issue time and expiry time
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(60 * 60);

        // Create JWT claims
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("learning-hub")
            .issuedAt(now)
            .expiresAt(expiry)
            .subject(user.getEmail())
            .claim("name", user.getName())
            .claim("role", user.getRole())
            .build();

        // Create JWT header
        JwsHeader header = JwsHeader
            .with(MacAlgorithm.HS256)
            .build();

        // Generate JWT token
        String token = jwtEncoder
            .encode(JwtEncoderParameters.from(header, claims))
            .getTokenValue();

        // Return token and user details
        return ResponseEntity.ok(Map.of(
            "message", "Login successful",
            "token", token,
            "tokenType", "Bearer",
            "id", user.getId(),
            "name", user.getName(),
            "email", user.getEmail(),
            "role", user.getRole()
        ));
    }
}