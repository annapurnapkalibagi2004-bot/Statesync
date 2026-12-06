package com.statesync.controller;

import com.statesync.dto.ConflictDtos;
import com.statesync.dto.StateDtos;
import com.statesync.security.UserPrincipal;
import com.statesync.service.ConflictService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conflicts")
public class ConflictController {

    private final ConflictService conflictService;

    public ConflictController(ConflictService conflictService) {
        this.conflictService = conflictService;
    }

    @GetMapping
    public ResponseEntity<List<ConflictDtos.ConflictDto>> getConflicts(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(conflictService.getUserConflicts(principal.getId()));
    }

    @PostMapping("/resolve")
    public ResponseEntity<StateDtos.StateResponseDto> resolveConflict(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ConflictDtos.ResolveConflictRequest request) {
        return ResponseEntity.ok(conflictService.resolveConflict(principal.getId(), request));
    }
}
