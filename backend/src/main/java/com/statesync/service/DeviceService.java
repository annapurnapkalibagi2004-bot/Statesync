package com.statesync.service;

import com.statesync.dto.AuthDtos;
import com.statesync.entity.Device;
import com.statesync.entity.User;
import com.statesync.repository.DeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public Device registerOrTouchDevice(User user, String deviceIdentifier, String deviceName,
                                        String deviceType, String browserInfo, String osInfo) {
        String resolvedIdentifier = (deviceIdentifier != null && !deviceIdentifier.isBlank())
                ? deviceIdentifier.trim()
                : "web-browser-default";

        Device device = deviceRepository.findByUserIdAndDeviceIdentifier(user.getId(), resolvedIdentifier)
                .orElseGet(() -> {
                    Device created = new Device();
                    created.setUser(user);
                    created.setDeviceIdentifier(resolvedIdentifier);
                    created.setDeviceName(deviceName != null && !deviceName.isBlank() ? deviceName : "Web Browser");
                    created.setDeviceType(deviceType != null && !deviceType.isBlank() ? deviceType : "DESKTOP");
                    return created;
                });

        if (deviceName != null && !deviceName.isBlank()) {
            device.setDeviceName(deviceName);
        }
        if (deviceType != null && !deviceType.isBlank()) {
            device.setDeviceType(deviceType);
        }
        if (browserInfo != null && !browserInfo.isBlank()) {
            device.setBrowserInfo(browserInfo);
        }
        if (osInfo != null && !osInfo.isBlank()) {
            device.setOsInfo(osInfo);
        }
        device.setLastSeenAt(Instant.now());
        device.setIsActive(true);
        return deviceRepository.save(device);
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.DeviceDto> getUserDevices(Long userId) {
        return deviceRepository.findByUserIdOrderByLastSeenAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public AuthDtos.DeviceDto toDto(Device device) {
        if (device == null) return null;
        AuthDtos.DeviceDto dto = new AuthDtos.DeviceDto();
        dto.setId(device.getId());
        dto.setDeviceIdentifier(device.getDeviceIdentifier());
        dto.setDeviceName(device.getDeviceName());
        dto.setDeviceType(device.getDeviceType());
        dto.setBrowserInfo(device.getBrowserInfo());
        dto.setOsInfo(device.getOsInfo());
        dto.setLastSeenAt(device.getLastSeenAt());
        dto.setIsActive(device.getIsActive());
        return dto;
    }
}
