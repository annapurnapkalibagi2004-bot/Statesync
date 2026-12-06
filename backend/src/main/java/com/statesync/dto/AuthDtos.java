package com.statesync.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class AuthDtos {

    public static class RegisterRequest {
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 60)
        private String username;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100)
        private String password;

        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        private String fullName;

        private String deviceIdentifier;
        private String deviceName;
        private String deviceType;
        private String browserInfo;
        private String osInfo;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getDeviceType() { return deviceType; }
        public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
        public String getBrowserInfo() { return browserInfo; }
        public void setBrowserInfo(String browserInfo) { this.browserInfo = browserInfo; }
        public String getOsInfo() { return osInfo; }
        public void setOsInfo(String osInfo) { this.osInfo = osInfo; }
    }

    public static class LoginRequest {
        @NotBlank(message = "Email or username is required")
        private String emailOrUsername;

        @NotBlank(message = "Password is required")
        private String password;

        private String deviceIdentifier;
        private String deviceName;
        private String deviceType;
        private String browserInfo;
        private String osInfo;

        public String getEmailOrUsername() { return emailOrUsername; }
        public void setEmailOrUsername(String emailOrUsername) { this.emailOrUsername = emailOrUsername; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getDeviceType() { return deviceType; }
        public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
        public String getBrowserInfo() { return browserInfo; }
        public void setBrowserInfo(String browserInfo) { this.browserInfo = browserInfo; }
        public String getOsInfo() { return osInfo; }
        public void setOsInfo(String osInfo) { this.osInfo = osInfo; }
    }

    public static class AuthResponse {
        private String token;
        private String tokenType = "Bearer";
        private UserProfileDto user;
        private DeviceDto device;
        private String sessionTokenId;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getTokenType() { return tokenType; }
        public void setTokenType(String tokenType) { this.tokenType = tokenType; }
        public UserProfileDto getUser() { return user; }
        public void setUser(UserProfileDto user) { this.user = user; }
        public DeviceDto getDevice() { return device; }
        public void setDevice(DeviceDto device) { this.device = device; }
        public String getSessionTokenId() { return sessionTokenId; }
        public void setSessionTokenId(String sessionTokenId) { this.sessionTokenId = sessionTokenId; }
    }

    public static class UserProfileDto {
        private Long id;
        private String username;
        private String email;
        private String fullName;
        private String role;
        private Boolean autoSyncEnabled;
        private Integer syncIntervalSeconds;
        private String preferredConflictStrategy;
        private Instant createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public Boolean getAutoSyncEnabled() { return autoSyncEnabled; }
        public void setAutoSyncEnabled(Boolean autoSyncEnabled) { this.autoSyncEnabled = autoSyncEnabled; }
        public Integer getSyncIntervalSeconds() { return syncIntervalSeconds; }
        public void setSyncIntervalSeconds(Integer syncIntervalSeconds) { this.syncIntervalSeconds = syncIntervalSeconds; }
        public String getPreferredConflictStrategy() { return preferredConflictStrategy; }
        public void setPreferredConflictStrategy(String preferredConflictStrategy) { this.preferredConflictStrategy = preferredConflictStrategy; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }

    public static class UpdateProfileRequest {
        private String fullName;
        private Boolean autoSyncEnabled;
        private Integer syncIntervalSeconds;
        private String preferredConflictStrategy;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public Boolean getAutoSyncEnabled() { return autoSyncEnabled; }
        public void setAutoSyncEnabled(Boolean autoSyncEnabled) { this.autoSyncEnabled = autoSyncEnabled; }
        public Integer getSyncIntervalSeconds() { return syncIntervalSeconds; }
        public void setSyncIntervalSeconds(Integer syncIntervalSeconds) { this.syncIntervalSeconds = syncIntervalSeconds; }
        public String getPreferredConflictStrategy() { return preferredConflictStrategy; }
        public void setPreferredConflictStrategy(String preferredConflictStrategy) { this.preferredConflictStrategy = preferredConflictStrategy; }
    }

    public static class DeviceDto {
        private Long id;
        private String deviceIdentifier;
        private String deviceName;
        private String deviceType;
        private String browserInfo;
        private String osInfo;
        private Instant lastSeenAt;
        private Boolean isActive;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getDeviceIdentifier() { return deviceIdentifier; }
        public void setDeviceIdentifier(String deviceIdentifier) { this.deviceIdentifier = deviceIdentifier; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public String getDeviceType() { return deviceType; }
        public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
        public String getBrowserInfo() { return browserInfo; }
        public void setBrowserInfo(String browserInfo) { this.browserInfo = browserInfo; }
        public String getOsInfo() { return osInfo; }
        public void setOsInfo(String osInfo) { this.osInfo = osInfo; }
        public Instant getLastSeenAt() { return lastSeenAt; }
        public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
        public Boolean getIsActive() { return isActive; }
        public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    }
}
