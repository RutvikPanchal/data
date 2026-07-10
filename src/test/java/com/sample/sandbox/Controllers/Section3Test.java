// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqCrossDcTestService;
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

// @WebMvcTest(Section3.class)
// class Section3Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqCrossDcTestService crossDcService;

//     @Test
//     void testQueueResolutionEndpoint() throws Exception {
//         when(crossDcService.executeQueueResolutionTest("QM1", "REMOTE.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "type", "queue-resolution"));

//         mockMvc.perform(post("/api/test/cross-dc/queue-resolution")
//                         .param("sourceQmgr", "QM1")
//                         .param("remoteQueueName", "REMOTE.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.type").value("queue-resolution"));
//     }

//     @Test
//     void testXmitDrainEndpoint() throws Exception {
//         when(crossDcService.executeXmitFunctionTest("QM1", "XMIT.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "type", "xmit-drain"));

//         mockMvc.perform(post("/api/test/cross-dc/xmit-drain")
//                         .param("sourceQmgr", "QM1")
//                         .param("xmitQueueName", "XMIT.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.type").value("xmit-drain"));
//     }

//     @Test
//     void testLatencyEndpoint() throws Exception {
//         when(crossDcService.executeLatencyTest("QM1", "REMOTE.Q", "QM2", "LOCAL.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "type", "latency"));

//         mockMvc.perform(post("/api/test/cross-dc/latency")
//                         .param("sourceQmgr", "QM1")
//                         .param("remoteQueueName", "REMOTE.Q")
//                         .param("targetQmgr", "QM2")
//                         .param("destinationLocalQueue", "LOCAL.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.type").value("latency"));
//     }

//     @Test
//     void testLoadStabilityEndpoint() throws Exception {
//         when(crossDcService.executeLowVolumeLoadTest("QM1", "REMOTE.Q", "QM2", "LOCAL.Q", 100))
//                 .thenReturn(Map.of("status", "PASSED", "type", "load-stability"));

//         mockMvc.perform(post("/api/test/cross-dc/load-stability")
//                         .param("sourceQmgr", "QM1")
//                         .param("remoteQueueName", "REMOTE.Q")
//                         .param("targetQmgr", "QM2")
//                         .param("destinationLocalQueue", "LOCAL.Q")
//                         .param("batchSize", "100"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.type").value("load-stability"));
//     }
// }
