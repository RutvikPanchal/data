package com.sample.sandbox.Service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SectionServicesTest {

    @SuppressWarnings("unchecked")
    @Test
    void section1EndToEndConfigReturnsPassedWhenQueueRoundTripSucceeds() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getMessagingApiPath()).thenReturn("/ibmmq/rest/v3/messaging/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);
        AtomicReference<Object> payloadHolder = new AtomicReference<>();

        RestClient.RequestHeadersUriSpec deleteUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec deleteHeadersSpec = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec deleteResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.contentType(any(MediaType.class))).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenAnswer(invocation -> {
            payloadHolder.set(invocation.getArgument(0));
            return postBodySpec;
        });
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.toBodilessEntity()).thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());

        when(restClient.delete()).thenReturn(deleteUriSpec);
        when(deleteUriSpec.uri(anyString())).thenReturn(deleteHeadersSpec);
        when(deleteHeadersSpec.header(anyString(), any())).thenReturn(deleteHeadersSpec);
        when(deleteHeadersSpec.retrieve()).thenReturn(deleteResponseSpec);
        when(deleteResponseSpec.toEntity(String.class)).thenAnswer(invocation -> ResponseEntity.ok(String.valueOf(payloadHolder.get())));

        Section1_svc service = new Section1_svc(clientFactory);

        Map<String, Object> result = service.runEndToEndConfigTest("QM1", "Q1");

        assertEquals("PASSED", result.get("status"));
        assertEquals(payloadHolder.get(), result.get("payloadVerified"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section1ChannelCycleReturnsPassedWhenPingSucceeds() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.contentType(any(MediaType.class))).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(Map.of("overallCompletionCode", 0));

        Section1_svc service = new Section1_svc(clientFactory);

        Map<String, Object> result = service.runChannelTestCycle("QM1", "MY.CHANNEL");

        assertEquals("PASSED", result.get("status"));
        assertEquals("SUCCESS", result.get("step2_channelPing"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section2SyntheticPutReturnsPassedWhenPostSucceeds() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getMessagingApiPath()).thenReturn("/ibmmq/rest/v3/messaging/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.contentType(any(MediaType.class))).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.toBodilessEntity()).thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());

        Section2_svc service = new Section2_svc(clientFactory);

        Map<String, Object> result = service.executeSyntheticPut("QM1", "Q1");

        assertEquals("PASSED", result.get("status"));
        assertTrue(result.containsKey("generatedCorrelationId"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section2SyntheticGetReturnsPayloadAndMqmdHeaders() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getMessagingApiPath()).thenReturn("/ibmmq/rest/v3/messaging/qmgr");

        RestClient.RequestHeadersUriSpec deleteUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestHeadersSpec deleteHeadersSpec = mock(RestClient.RequestHeadersSpec.class);
        RestClient.ResponseSpec deleteResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.delete()).thenReturn(deleteUriSpec);
        when(deleteUriSpec.uri(anyString())).thenReturn(deleteHeadersSpec);
        when(deleteHeadersSpec.header(anyString(), any())).thenReturn(deleteHeadersSpec);
        when(deleteHeadersSpec.retrieve()).thenReturn(deleteResponseSpec);

        HttpHeaders headers = new HttpHeaders();
        headers.add("ibm-mq-md-format", "MQSTR   ");
        when(deleteResponseSpec.toEntity(String.class)).thenReturn(new ResponseEntity<>("payload", headers, HttpStatus.OK));

        Section2_svc service = new Section2_svc(clientFactory);

        Map<String, Object> result = service.executeSyntheticGet("QM1", "Q1", "CORRELID123");

        assertEquals("PASSED", result.get("status"));
        assertEquals("VALID_STRING_FORMAT", result.get("mqmdValidation"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section3QueueResolutionReturnsResolvedRemoteDestination() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(Map.of(
                "commandResponse", List.of(Map.of(
                        "parameters", Map.of(
                                "type", "QREMOTE",
                                "rname", "TARGETQ",
                                "rqmname", "QM2",
                                "xmitq", "XMITQ"
                        )
                ))
        ));

        Section3_svc service = new Section3_svc(clientFactory);

        Map<String, Object> result = service.executeQueueResolutionTest("QM1", "REMOTEQ");

        assertEquals("PASSED", result.get("status"));
        assertEquals("TARGETQ", result.get("resolvedRemoteQueue"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section4AliasResolutionReturnsPassedWhenAliasTargetsExpectedQueue() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(Map.of(
                "commandResponse", List.of(Map.of(
                        "parameters", Map.of(
                                "target", "TARGETQ",
                                "put", "enabled",
                                "get", "enabled"
                        )
                ))
        ));

        Section4_svc service = new Section4_svc(clientFactory);

        Map<String, Object> result = service.executeAliasResolutionTest("QM1", "ALIASQ", "TARGETQ");

        assertEquals("PASSED", result.get("status"));
        assertEquals("TARGETQ", result.get("actualResolvedTarget"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section5ChlauthDriftReturnsDriftDetectedWhenValuesDiffer() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(Map.of(
                "commandResponse", List.of(Map.of(
                        "parameters", Map.of(
                                "usersrc", "APP1",
                                "mcauser", "mqm",
                                "address", "10.0.0.1"
                        )
                ))
        ));

        Section5_svc service = new Section5_svc(clientFactory);

        Map<String, Object> result = service.executeChlauthDriftTest("QM1", "CHL1", "APP2", "mqm", "10.0.0.2");

        assertEquals("DRIFT_DETECTED", result.get("status"));
        assertTrue(((List<String>) result.get("violations")).size() >= 2);
    }

    @SuppressWarnings("unchecked")
    @Test
    void section5AccessRightsReturnsPassedWhenForbiddenExceptionIsThrown() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getMessagingApiPath()).thenReturn("/ibmmq/rest/v3/messaging/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.contentType(any(MediaType.class))).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.toBodilessEntity()).thenThrow(new HttpClientErrorException(HttpStatus.FORBIDDEN));

        Section5_svc service = new Section5_svc(clientFactory);

        Map<String, Object> result = service.executeAccessRightsTest("QM1", "Q1");

        assertEquals("PASSED", result.get("status"));
        assertEquals(HttpStatus.FORBIDDEN.value(), result.get("httpStatusCodeReturned"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section6ChannelReactivationReturnsPassedWhenChannelAlreadyRunning() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(Map.of(
                "commandResponse", List.of(Map.of("parameters", Map.of("status", "RUNNING")))
        ));

        Section6_svc service = new Section6_svc(clientFactory);

        Map<String, Object> result = service.executeChannelReactivationTest("QM1", "CHL1");

        assertEquals("PASSED", result.get("status"));
        assertEquals("running", result.get("initialChannelStatus"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void section6StateConsistencyDiffReturnsDriftWhenParametersDiffer() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.buildHostUrl("QM2")).thenReturn("https://localhost:9444");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(
                Map.of("commandResponse", List.of(Map.of("parameters", Map.of("maxmsgl", "1000", "defprty", "0", "msgdelivery", "1")))),
                Map.of("commandResponse", List.of(Map.of("parameters", Map.of("maxmsgl", "2000", "defprty", "0", "msgdelivery", "1"))))
        );

        Section6_svc service = new Section6_svc(clientFactory);

        Map<String, Object> result = service.executeStateConsistencyDiff("QM1", "QM2", "Q1", "Q2");

        assertEquals("DRIFT_DETECTED", result.get("status"));
        assertTrue(((List<String>) result.get("differences")).size() > 0);
    }

    @SuppressWarnings("unchecked")
    @Test
    void section7EventFeedReturnsPassedWhenDepthIncreases() {
        SYN_TESTING_MqRestClientFactory clientFactory = mock(SYN_TESTING_MqRestClientFactory.class);
        RestClient restClient = mock(RestClient.class);
        when(clientFactory.createClient()).thenReturn(restClient);
        when(clientFactory.buildHostUrl("QM1")).thenReturn("https://localhost:9443");
        when(clientFactory.getAdminApiPath()).thenReturn("/ibmmq/rest/v3/admin/action/qmgr");

        RestClient.RequestBodyUriSpec postUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec postBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec postResponseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.body(any())).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(postResponseSpec);
        when(postResponseSpec.body(Map.class)).thenReturn(
                Map.of("commandResponse", List.of(Map.of("parameters", Map.of("cmdev", "enabled")))),
                Map.of("commandResponse", List.of(Map.of("parameters", Map.of("curdepth", 2)))),
                Map.of("commandResponse", List.of(Map.of("parameters", Map.of("curdepth", 3))))
        );

        Section7_svc service = new Section7_svc(clientFactory);

        Map<String, Object> result = service.executeEventFeedTest("QM1");

        assertEquals("PASSED", result.get("status"));
        assertEquals(1, result.get("registeredEventDelta"));
    }
}
