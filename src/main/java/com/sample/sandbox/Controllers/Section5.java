package com.sample.sandbox.Controllers;

import com.sample.sandbox.Service.MqSecurityTestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test/security")
public class Section5 {

    private final MqSecurityTestService securityTestService;

    public Section5(MqSecurityTestService securityTestService) {
        this.securityTestService = securityTestService;
    }

    @GetMapping("/chlauth-drift-audit")
    public ResponseEntity<Map<String, Object>> checkChannelAuthenticationDrift(
            @RequestParam String sourceQmgr,
            @RequestParam String channelName,
            @RequestParam(required = false) String expectedUserSrc,
            @RequestParam(required = false) String expectedMcaUser,
            @RequestParam(required = false) String expectedAddressMap) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "CHLAUTH Configuration Drift Audit");
        
        Map<String, Object> result = securityTestService.executeChlauthDriftTest(
                sourceQmgr, channelName, expectedUserSrc, expectedMcaUser, expectedAddressMap
        );
        
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/access-rights")
    public ResponseEntity<Map<String, Object>> verifyAccessPermissions(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Access Rights Test");

        Map<String, Object> result = securityTestService.executeAccessRightsTest(sourceQmgr, targetQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tls-enforcement")
    public ResponseEntity<Map<String, Object>> verifyCipherEnforcement(
            @RequestParam String mqHost,
            @RequestParam int port) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "TLS Enforcement Test");

        Map<String, Object> result = securityTestService.executeProactiveTlsAudit(mqHost, port);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }
}
