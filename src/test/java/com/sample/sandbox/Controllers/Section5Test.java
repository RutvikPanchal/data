// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqSecurityTestService;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
// import org.springframework.test.context.bean.override.mockito.MockitoBean;
// import org.springframework.test.web.servlet.MockMvc;

// import java.util.Map;

// import static org.mockito.Mockito.when;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest(Section5.class)
// class Section5Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqSecurityTestService securityTestService;

//     @Test
//     void testChlauthDriftAuditEndpoint() throws Exception {
//         when(securityTestService.executeChlauthDriftTest("QM1", "CHL1", "userA", "mcaUser", "1.1.1.1"))
//                 .thenReturn(Map.of("status", "PASSED", "audit", "chlauth"));

//         mockMvc.perform(get("/api/test/security/chlauth-drift-audit")
//                         .param("sourceQmgr", "QM1")
//                         .param("channelName", "CHL1")
//                         .param("expectedUserSrc", "userA")
//                         .param("expectedMcaUser", "mcaUser")
//                         .param("expectedAddressMap", "1.1.1.1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("CHLAUTH Configuration Drift Audit"))
//                 .andExpect(jsonPath("$.status").value("PASSED"));
//     }

//     @Test
//     void testAccessRightsEndpoint() throws Exception {
//         when(securityTestService.executeAccessRightsTest("QM1", "DEV.QUEUE.1"))
//                 .thenReturn(Map.of("status", "PASSED", "access", "granted"));

//         mockMvc.perform(get("/api/test/security/access-rights")
//                         .param("sourceQmgr", "QM1")
//                         .param("targetQueue", "DEV.QUEUE.1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("Access Rights Test"))
//                 .andExpect(jsonPath("$.access").value("granted"));
//     }

//     @Test
//     void testTlsEnforcementEndpoint() throws Exception {
//         when(securityTestService.executeProactiveTlsAudit("localhost", 1414))
//                 .thenReturn(Map.of("status", "PASSED", "tls", "enforced"));

//         mockMvc.perform(get("/api/test/security/tls-enforcement")
//                         .param("mqHost", "localhost")
//                         .param("port", "1414"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("TLS Enforcement Test"))
//                 .andExpect(jsonPath("$.tls").value("enforced"));
//     }
// }
