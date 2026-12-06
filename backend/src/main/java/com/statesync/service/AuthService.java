package com.statesync.service;

import com.statesync.dto.AuthDtos;
import com.statesync.dto.HistoryDtos;
import com.statesync.entity.Device;
import com.statesync.entity.User;
import com.statesync.entity.UserSession;
import com.statesync.entity.Workspace;
import com.statesync.exception.BadRequestException;
import com.statesync.exception.ResourceNotFoundException;
import com.statesync.repository.UserRepository;
import com.statesync.repository.UserSessionRepository;
import com.statesync.repository.WorkspaceRepository;
import com.statesync.security.JwtTokenProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final WorkspaceRepository workspaceRepository;
    private final DeviceService deviceService;
    private final ActivityLogService activityLogService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       UserSessionRepository userSessionRepository,
                       WorkspaceRepository workspaceRepository,
                       DeviceService deviceService,
                       ActivityLogService activityLogService,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.workspaceRepository = workspaceRepository;
        this.deviceService = deviceService;
        this.activityLogService = activityLogService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String username = request.getUsername().trim();

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with this email already exists");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BadRequestException("Username is already taken");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setRole("USER");
        user = userRepository.save(user);

        Device device = deviceService.registerOrTouchDevice(
                user, request.getDeviceIdentifier(), request.getDeviceName(),
                request.getDeviceType(), request.getBrowserInfo(), request.getOsInfo());

        UserSession session = createSession(user, device, "/dashboard");
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getUsername(), session.getSessionTokenId());

        activityLogService.log(user, null, device, "USER_REGISTERED",
                "Registered account and initialized device " + device.getDeviceName(), null);

        return buildAuthResponse(token, user, device, session.getSessionTokenId());
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.getEmailOrUsername().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(identifier, request.getPassword())
        );

        User user = userRepository.findByEmail(identifier)
                .or(() -> userRepository.findByUsername(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Device device = deviceService.registerOrTouchDevice(
                user, request.getDeviceIdentifier(), request.getDeviceName(),
                request.getDeviceType(), request.getBrowserInfo(), request.getOsInfo());

        UserSession session = createSession(user, device, "/dashboard");
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getUsername(), session.getSessionTokenId());

        activityLogService.log(user, null, device, "USER_LOGIN",
                "Logged in from " + device.getDeviceName(), null);

        return buildAuthResponse(token, user, device, session.getSessionTokenId());
    }

    @Transactional
    public void logout(Long userId, String sessionTokenId) {
        if (sessionTokenId != null && !sessionTokenId.isBlank()) {
            userSessionRepository.findBySessionTokenId(sessionTokenId).ifPresent(session -> {
                if (session.getUser().getId().equals(userId)) {
                    session.setSessionStatus("ENDED");
                    session.setEndedAt(Instant.now());
                    userSessionRepository.save(session);
                }
            });
        }
        userRepository.findById(userId).ifPresent(user ->
                activityLogService.log(user, null, null, "USER_LOGOUT", "User logged out of session", null));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfileDto getProfile(Long userId) {
        User user = getUserEntity(userId);
        return toProfileDto(user);
    }

    @Transactional
    public AuthDtos.UserProfileDto updateProfile(Long userId, AuthDtos.UpdateProfileRequest request) {
        User user = getUserEntity(userId);
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getAutoSyncEnabled() != null) {
            user.setAutoSyncEnabled(request.getAutoSyncEnabled());
        }
        if (request.getSyncIntervalSeconds() != null && request.getSyncIntervalSeconds() >= 2) {
            user.setSyncIntervalSeconds(request.getSyncIntervalSeconds());
        }
        if (request.getPreferredConflictStrategy() != null && !request.getPreferredConflictStrategy().isBlank()) {
            user.setPreferredConflictStrategy(request.getPreferredConflictStrategy());
        }
        user = userRepository.save(user);
        activityLogService.log(user, null, null, "PROFILE_UPDATED", "Updated sync and profile settings", null);
        return toProfileDto(user);
    }

    @Transactional
    public void updateSessionHeartbeat(Long userId, String sessionTokenId, Long workspaceId, String lastRoute) {
        if (sessionTokenId == null || sessionTokenId.isBlank()) return;
        userSessionRepository.findBySessionTokenId(sessionTokenId).ifPresent(session -> {
            if (!session.getUser().getId().equals(userId)) return;
            session.setLastHeartbeatAt(Instant.now());
            session.setSessionStatus("ACTIVE");
            if (lastRoute != null && !lastRoute.isBlank()) {
                session.setLastRoute(lastRoute);
            }
            if (workspaceId != null) {
                Workspace ws = workspaceRepository.findByIdAndUserId(workspaceId, userId).orElse(null);
                if (ws != null) {
                    session.setWorkspace(ws);
                }
            }
            userSessionRepository.save(session);
        });
    }

    @Transactional(readOnly = true)
    public List<HistoryDtos.UserSessionDto> getUserSessions(Long userId) {
        return userSessionRepository.findByUserIdOrderByLastHeartbeatAtDesc(userId)
                .stream()
                .map(this::toSessionDto)
                .toList();
    }

    public User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public HistoryDtos.UserSessionDto toSessionDto(UserSession session) {
        if (session == null) return null;
        HistoryDtos.UserSessionDto dto = new HistoryDtos.UserSessionDto();
        dto.setId(session.getId());
        dto.setWorkspaceId(session.getWorkspace() != null ? session.getWorkspace().getId() : null);
        dto.setWorkspaceTitle(session.getWorkspace() != null ? session.getWorkspace().getTitle() : null);
        dto.setWorkflowStage(session.getWorkspace() != null ? session.getWorkspace().getWorkflowStage() : null);
        dto.setDeviceName(session.getDevice() != null ? session.getDevice().getDeviceName() : "Web Browser");
        dto.setDeviceType(session.getDevice() != null ? session.getDevice().getDeviceType() : "DESKTOP");
        dto.setBrowserInfo(session.getDevice() != null ? session.getDevice().getBrowserInfo() : null);
        dto.setSessionTokenId(session.getSessionTokenId());
        dto.setLastRoute(session.getLastRoute());
        dto.setSessionStatus(session.getSessionStatus());
        dto.setStartedAt(session.getStartedAt());
        dto.setLastHeartbeatAt(session.getLastHeartbeatAt());
        dto.setEndedAt(session.getEndedAt());
        return dto;
    }

    private UserSession createSession(User user, Device device, String lastRoute) {
        UserSession session = new UserSession();
        session.setUser(user);
        session.setDevice(device);
        session.setSessionTokenId(UUID.randomUUID().toString());
        session.setLastRoute(lastRoute);
        session.setSessionStatus("ACTIVE");
        return userSessionRepository.save(session);
    }

    private AuthDtos.AuthResponse buildAuthResponse(String token, User user, Device device, String sessionTokenId) {
        AuthDtos.AuthResponse response = new AuthDtos.AuthResponse();
        response.setToken(token);
        response.setUser(toProfileDto(user));
        response.setDevice(deviceService.toDto(device));
        response.setSessionTokenId(sessionTokenId);
        return response;
    }

    private AuthDtos.UserProfileDto toProfileDto(User user) {
        AuthDtos.UserProfileDto dto = new AuthDtos.UserProfileDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setRole(user.getRole());
        dto.setAutoSyncEnabled(user.getAutoSyncEnabled());
        dto.setSyncIntervalSeconds(user.getSyncIntervalSeconds());
        dto.setPreferredConflictStrategy(user.getPreferredConflictStrategy());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }
}
