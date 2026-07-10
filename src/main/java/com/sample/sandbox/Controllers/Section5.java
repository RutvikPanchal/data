package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

import com.sample.sandbox.Service.Section5_svc;

// Security & Access Control Tests
@RestController
@RequestMapping("/api/test/security")
@Tag(name = "Section 5: Security & Policy Validation Tests", description = "Endpoints validating MQ security configuration, channel auth, access permissions, and TLS enforcement.")
public class Section5 {

    @Autowired
    private Section5_svc section5_svc;

    // 5.a - CHLAUTH Mapping Test - Validate allow/deny rules and MCAUSER mapping.
    @GetMapping("/chlauth-drift-audit")
    @Operation(summary = "1. Channel Authentication Drift Audit", description = "Audits channel authentication entries against expected MCA user, address map, and channel source values.")
    public ResponseEntity<Map<String, Object>> checkChannelAuthenticationDrift(
            @RequestParam String sourceQmgr,
            @RequestParam String channelName,
            @RequestParam(required = false) String expectedUserSrc,
            @RequestParam(required = false) String expectedMcaUser,
            @RequestParam(required = false) String expectedAddressMap) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "CHLAUTH Configuration Drift Audit");
        
        Map<String, Object> result = section5_svc.executeChlauthDriftTest(
                sourceQmgr, channelName, expectedUserSrc, expectedMcaUser, expectedAddressMap
        );
        
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    // 5.b - Access Rights Test - Confirm correct permissions for synthetic put/get operations.
    @GetMapping("/access-rights")
    @Operation(summary = "2. Access Rights Validation", description = "Validates queue-level access permissions for the provided queue manager and target queue.")
    public ResponseEntity<Map<String, Object>> verifyAccessPermissions(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Access Rights Test");

        Map<String, Object> result = section5_svc.executeAccessRightsTest(sourceQmgr, targetQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    // 5.c - TLS Enforcement Test - Ensure only secure ciphers work and weak ciphers fail.
    @GetMapping("/tls-enforcement")
    @Operation(summary = "3. TLS Enforcement Validation", description = "Checks MQ listener TLS enforcement and cipher configuration for the specified host and port.")
    public ResponseEntity<Map<String, Object>> verifyCipherEnforcement(
            @RequestParam String mqHost,
            @RequestParam int port) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "TLS Enforcement Test");

        Map<String, Object> result = section5_svc.executeProactiveTlsAudit(mqHost, port);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }
}
