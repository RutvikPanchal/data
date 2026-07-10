// package com.sample.sandbox.Controllers;

// import com.sample.sandbox.Service.MqChannelTestService;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
// import org.springframework.test.context.bean.override.mockito.MockitoBean;
// import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
// import org.springframework.test.web.servlet.MockMvc;

// import java.util.Map;

// import static org.mockito.ArgumentMatchers.anyInt;
// import static org.mockito.ArgumentMatchers.anyString;
// import static org.mockito.Mockito.doReturn;
// import static org.mockito.Mockito.when;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest(Section1.class)
// class Section1Test {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockitoBean
//     private MqChannelTestService mqChannelTestService;

//     @MockitoSpyBean
//     private Section1 section1;

//     @Test
//     void testEndToEndConfigEndpoint() throws Exception {
//         when(mqChannelTestService.runEndToEndConfigTest("QM1", "DEV.QUEUE.1"))
//                 .thenReturn(Map.of("status", "PASSED", "detail", "end-to-end check complete"));

//         mockMvc.perform(get("/section1/1"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.detail").value("end-to-end check complete"));
//     }

//     @Test
//     void testChannelTestsEndpoint() throws Exception {
//         when(mqChannelTestService.runChannelTestCycle("QM1", "QM1.TO.QM2"))
//                 .thenReturn(Map.of("status", "PASSED", "detail", "channel cycle healthy"));

//         mockMvc.perform(get("/section1/2"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.detail").value("channel cycle healthy"));
//     }

//     @Test
//     void testTlsHandshakeEndpoint() throws Exception {
//         doReturn(Map.of("status", "PASSED", "portType", "TLS_ENCRYPTED"))
//                 .when(section1).TestTlsHandshake(anyString(), anyInt());

//         mockMvc.perform(get("/section1/3"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.status").value("PASSED"))
//                 .andExpect(jsonPath("$.portType").value("TLS_ENCRYPTED"));
//     }

//     @Test
//     void testFirewallPathValidationEndpoint() throws Exception {
//         doReturn("Success").when(section1).FirewallPathValidation();

//         mockMvc.perform(get("/section1/4"))
//                 .andExpect(status().isOk())
//                 .andExpect(content().string("Success"));
//     }
// }
