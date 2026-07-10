// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqAliasTestingService;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
// import org.springframework.test.context.bean.override.mockito.MockitoBean;
// import org.springframework.test.web.servlet.MockMvc;

// import java.util.Map;

// import static org.mockito.Mockito.when;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest(Section4.class)
// class Section4Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqAliasTestingService mqAliasTestingService;

//     @Test
//     void testAliasQueueResolutionEndpoint() throws Exception {
//         when(mqAliasTestingService.executeAliasResolutionTest("QM1", "PRODUCTION.Q", "HERITAGE.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "alias", "production"));
//         when(mqAliasTestingService.executeAliasResolutionTest("QM1", "STAGING.Q", "NGDC.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "alias", "staging"));

//         mockMvc.perform(post("/api/test/alias-routing/alias-queues-resolution")
//                         .param("sourceQmgr", "QM1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.productionAliasTest.status").value("PASSED"))
//                 .andExpect(jsonPath("$.stagingAliasTest.status").value("PASSED"));
//     }

//     @Test
//     void testRoutingFlipSimulationEndpoint() throws Exception {
//         when(mqAliasTestingService.executeRoutingFlipSimulation("QM1", "QM2", "PRODUCTION.Q", "STAGING.Q", "HERITAGE.Q", "NGDC.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "simulation", "routing-flip"));

//         mockMvc.perform(post("/api/test/alias-routing/routing-flip-simulation")
//                         .param("sourceQmgr", "QM1")
//                         .param("targetQmgr", "QM2"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.simulation").value("routing-flip"));
//     }

//     @Test
//     void testBlueGreenAliasEndpoint() throws Exception {
//         when(mqAliasTestingService.executeBlueGreenTest("QM1", "PRODUCTION.Q", "STAGING.Q", "HERITAGE.Q", "NGDC.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "alias", "blue-green"));

//         mockMvc.perform(post("/api/test/alias-routing/blue-green-alias")
//                         .param("sourceQmgr", "QM1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.alias").value("blue-green"));
//     }
// }
