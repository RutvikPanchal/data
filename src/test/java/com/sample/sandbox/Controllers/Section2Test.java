// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqQueueTestService;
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

// @WebMvcTest(Section2.class)
// class Section2Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqQueueTestService mqQueueTestService;

//     @Test
//     void testSyntheticPutEndpoint() throws Exception {
//         when(mqQueueTestService.executeSyntheticPut("QM1", "DEV.QUEUE.1"))
//                 .thenReturn(Map.of("status", "PASSED", "operation", "put"));

//         mockMvc.perform(post("/api/test/queue/put")
//                         .param("qmgrName", "QM1")
//                         .param("queueName", "DEV.QUEUE.1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.operation").value("put"));
//     }

//     @Test
//     void testSyntheticGetEndpoint() throws Exception {
//         when(mqQueueTestService.executeSyntheticGet("QM1", "DEV.QUEUE.1", "ABC123"))
//                 .thenReturn(Map.of("status", "PASSED", "operation", "get"));

//         mockMvc.perform(post("/api/test/queue/get")
//                         .param("qmgrName", "QM1")
//                         .param("queueName", "DEV.QUEUE.1")
//                         .param("correlationId", "ABC123"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.operation").value("get"));
//     }

//     @Test
//     void testRoundTripEndpoint() throws Exception {
//         when(mqQueueTestService.executeRoundTripTest("QM1", "REMOTE.Q", "QM2", "LOCAL.Q"))
//                 .thenReturn(Map.of("status", "PASSED", "operation", "round-trip"));

//         mockMvc.perform(post("/api/test/queue/round-trip")
//                         .param("sourceQmgr", "QM1")
//                         .param("remoteQueueDefinition", "REMOTE.Q")
//                         .param("targetQmgr", "QM2")
//                         .param("destinationLocalQueue", "LOCAL.Q"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.operation").value("round-trip"));
//     }

//     @Test
//     void testDepthBehaviorEndpoint() throws Exception {
//         when(mqQueueTestService.executeDepthBehaviorTest("QM1", "DEV.QUEUE.1"))
//                 .thenReturn(Map.of("status", "PASSED", "operation", "depth-behavior"));

//         mockMvc.perform(post("/api/test/queue/depth-behavior")
//                         .param("qmgrName", "QM1")
//                         .param("queueName", "DEV.QUEUE.1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.operation").value("depth-behavior"));
//     }
// }
