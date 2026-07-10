// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqFallbackTestingService;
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

// @WebMvcTest(Section6.class)
// class Section6Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqFallbackTestingService fallbackTestService;

//     @Test
//     void testRollbackFlipEndpoint() throws Exception {
//         when(fallbackTestService.executeRoutingFlipSimulation("QM1", "QM2", "PRODUCTION.Q", "STAGING.Q", "HERITAGE.Q", "NGDC.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "phase", "rollback-flip"));

//         mockMvc.perform(post("/api/test/fallback/rollback-flip")
//                         .param("sourceQmgr", "QM1")
//                         .param("targetQmgr", "QM2"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("Rollback Alias Flip Test"))
//                 .andExpect(jsonPath("$.status").value("PASSED"));
//     }

//     @Test
//     void testChannelReactivationEndpoint() throws Exception {
//         when(fallbackTestService.executeChannelReactivationTest("QM1", "LEGACY.CH"))
//                 .thenReturn(Map.of("status", "PASSED", "action", "channel-reactivation"));

//         mockMvc.perform(post("/api/test/fallback/channel-reactivation")
//                         .param("sourceQmgr", "QM1")
//                         .param("legacyChannel", "LEGACY.CH"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("Legacy Channel Reactivation Test"))
//                 .andExpect(jsonPath("$.status").value("PASSED"));
//     }

//     @Test
//     void testConsistencyDiffEndpoint() throws Exception {
//         when(fallbackTestService.executeStateConsistencyDiff("QM1", "QM2", "SRC.Q", "TGT.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "comparison", "consistency-diff"));

//         mockMvc.perform(get("/api/test/fallback/consistency-diff")
//                         .param("sourceQmgr", "QM1")
//                         .param("targetQmgr", "QM2")
//                         .param("sourceQueue", "SRC.Q")
//                         .param("targetQueue", "TGT.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.testSuiteSegment").value("State Consistency Diff Test"))
//                 .andExpect(jsonPath("$.comparison").value("consistency-diff"));
//     }
// }
