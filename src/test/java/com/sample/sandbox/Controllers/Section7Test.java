// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqMonitoringTestService;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
// import org.springframework.test.context.bean.override.mockito.MockitoBean;
// import org.springframework.test.web.servlet.MockMvc;

// import java.util.Map;

// import static org.mockito.Mockito.when;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest(Section7.class)
// class Section7Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqMonitoringTestService monitoringTestService;

//     @Test
//     void testHeartbeatEndpoint() throws Exception {
//         when(monitoringTestService.executeRoundTripTest("QM1", "HEARTBEAT.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "monitoring", "heartbeat"));

//         mockMvc.perform(post("/api/test/monitoring/heartbeat")
//                         .param("sourceQmgr", "QM1")
//                         .param("targetQueue", "HEARTBEAT.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("Synthetic Heartbeat Check"))
//                 .andExpect(jsonPath("$.status").value("PASSED"));
//     }

//     @Test
//     void testEventFeedEndpoint() throws Exception {
//         when(monitoringTestService.executeEventFeedTest("QM1"))
//                 .thenReturn(Map.of("status", "PASSED", "monitoring", "event-feed"));

//         mockMvc.perform(get("/api/test/monitoring/event-feed")
//                         .param("sourceQmgr", "QM1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("MQ Native Event Feed Audit"))
//                 .andExpect(jsonPath("$.status").value("PASSED"));
//     }

//     @Test
//     void testAlertValidationEndpoint() throws Exception {
//         when(monitoringTestService.executeDepthBehaviorTest("QM1", "ALERT.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "monitoring", "alert-validation"));

//         mockMvc.perform(post("/api/test/monitoring/alert-validation")
//                         .param("sourceQmgr", "QM1")
//                         .param("testQueue", "ALERT.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("Alert Verification Simulation"))
//                 .andExpect(jsonPath("$.status").value("PASSED"));
//     }
// }
