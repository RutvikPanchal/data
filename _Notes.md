I am part of an IBM MQ project. There's this IBM MQ Appliance deployed in a network. It is accessed from an OpenShift cluster, that's where we deploy apps that connect to IBM MQ (I suppose). Now I am a complete beginner when it comes to IBM MQ, I don't know anything about it. I am tasked with creating Synthetic Testing. Here's what I am supposed to build:

Connectivity & Channel Health Tests:
1.a - End to end config testing - MVP
1.b - Ping Sender/Receiver Channels - Synthetic channel START, STOP, PING cycles.
1.c - TLS Handshake Test - Validate cipher suites, certificate validity, expiry, trust chain.
1.d - Firewall Path Validation - Confirm connectivity between NGDC <-> Heritage endpoints (synthetic socket open).
1.e - AVI VIP Reachability Test - Hit virtual service VIPs to ensure load balancer, pool and health monitor are - functioning.

Queue-Level Synthetic Tests:
2.a - Synthetic Put Test - Insert probe message into a local or remote queue.
2.b - Synthetic Get Test - Retrieve probe message and validate payload and MQMD.
2.c - Round-Trip Queue Test - Validate end-to-end MQ flow via XMIT and remote queues.
2.d - Queue Depth Behaviour Test - Validate depth updates, threshold alerts, and monitoring triggers.

End-to-End Cross-Datacenter Tests:
3.a - Remote Queue Resolution Tests - Validate RNAME + RQMGR resolution.
3.b - Transmission Queue Function Tests - Validate XMIT queues enqueue and drain properly.
3.c - Cross-DC Latency Test - Measure round-trip message time vs baseline.
3.d - Low-Volume Load Test - Send small batches (50-500 msgs) to validate routing stability.

Alias & Routing Tests:
4.a - Alias Resolution Test - Ensure alias queues resolve to expected targets.
4.b - Routing Flip Simulation - Validate Heritage -> NGDC routing flip without real traffic.
4.c - Blue/Green Alias Test - Confirm alias behaviour across dual destinations.

Security & Access Control Tests:
5.a - CHLAUTH Mapping Test - Validate allow/deny rules and MCAUSER mapping.
5.b - Access Rights Test - Confirm correct permissions for synthetic put/get operations.
5.c - TLS Enforcement Test - Ensure only secure ciphers work and weak ciphers fail.

Fallback & Rollback Tests:
6.a - Rollback Alias Flip Test - Flip routing back to Heritage and confirm correct flow.
6.b - Legacy Channel Reactivation Test - Ensure old channels can still activate if rollback is required.
6.c - State Consistency Diff Test - Compare pre- vs post-migration definitions for drift detection.

Monitoring & Observability Tests:
7.a - Synthetic Heartbeat Messages - Periodic probe messages for health verification.
7.b - MQ Event Feed Test - Validate queue and channel event message flow correctly.
7.c - Alert Validation Test - Trigger synthetic warnings to confirm alerting paths.

Load Balancer & DNS Tests:
8.a - AVI Pool Failover Test - Disable a pool member and ensure VIP still routes correctly.
8.b - DNS Resolution Test - Confirm NGDC aliases resolve properly for applications.
8.c - Synthetic MQ Client Connection Test - MQ client connects through VIP using TLS handshake.
