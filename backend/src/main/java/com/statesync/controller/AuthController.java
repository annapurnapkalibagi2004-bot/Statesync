package com.statesync.controller;

import com.statesync.dto.AuthDtos;
import com.statesync.dto.HistoryDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.AuthService;
import com.statesync.service.DeviceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final DeviceService deviceService;

    public AuthController(AuthService authService, DeviceService deviceService) {
        this.authService = authService;
        this.deviceService = deviceService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "X-Session-Token", required = false) String sessionTokenHeader,
            @RequestBody(required = false) Map<String, String> body) {
        String sessionTokenId = sessionTokenHeader != null
                ? sessionTokenHeader
                : (body != null ? body.get("sessionTokenId") : null);
        authService.logout(principal.getId(), sessionTokenId);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @GetMapping("/profile")
    public ResponseEntity<AuthDtos.UserProfileDto> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getId()));
    }

    @PutMapping("/profile")
    public ResponseEntity<AuthDtos.UserProfileDto> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody AuthDtos.UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(principal.getId(), request));
    }

    @GetMapping("/devices")
    public ResponseEntity<List<AuthDtos.DeviceDto>> getDevices(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(deviceService.getUserDevices(principal.getId()));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<HistoryDtos.UserSessionDto>> getSessions(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getUserSessions(principal.getId()));
    }

    @PostMapping("/sessions/heartbeat")
    public ResponseEntity<Map<String, String>> heartbeat(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> payload) {
        String sessionTokenId = payload.get("sessionTokenId") != null ? payload.get("sessionTokenId").toString() : null;
        Long workspaceId = payload.get("workspaceId") != null ? Long.valueOf(payload.get("workspaceId").toString()) : null;
        String lastRoute = payload.get("lastRoute") != null ? payload.get("lastRoute").toString() : null;
        authService.updateSessionHeartbeat(principal.getId(), sessionTokenId, workspaceId, lastRoute);
        return ResponseEntity.ok(Map.of("status", "OK"));
    }
}
