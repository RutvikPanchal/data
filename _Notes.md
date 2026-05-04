XRozwsISA8KATN2sPHS8LBDYPT0mUE3C4FrZ

I am part of an IBM MQ project. There's this IBM MQ Appliance deployed in a network. It is accessed from an OpenShift cluster, that's where we deploy apps that connect to IBM MQ (I suppose). Now I am a complete beginner when it comes to IBM MQ, I don't know anything about it. I am tasked with creating Synthetic Testing. Here's what I am supposed to build:

Connectivity & Channel Health Tests:
- End to end config testing - MVP
- Ping Sender/Receiver Channels - Synthetic channel START, STOP, PING cycles.
- TLS Handshake Test - Validate cipher suites, certificate validity, expiry, trust chain.
- Firewall Path Validation - Confirm connectivity between NGDC <-> Heritage endpoints (synthetic socket open).
- AVI VIP Reachability Test - Hit virtual service VIPs to ensure load balancer, pool and health monitor are - functioning.

Queue-Level Synthetic Tests:
- Synthetic Put Test - Insert probe message into a local or remote queue.
- Synthetic Get Test - Retrieve probe message and validate payload and MQMD.
- Round-Trip Queue Test - Validate end-to-end MQ flow via XMIT and remote queues.
- Queue Depth Behaviour Test - Validate depth updates, threshold alerts, and monitoring triggers.

End-to-End Cross-Datacenter Tests:
- Remote Queue Resolution Tests - Validate RNAME + RQMGR resolution.
- Transmission Queue Function Tests - Validate XMIT queues enqueue and drain properly.
- Cross-DC Latency Test - Measure round-trip message time vs baseline.
- Low-Volume Load Test - Send small batches (50-500 msgs) to validate routing stability.

Alias & Routing Tests:
- Alias Resolution Test - Ensure alias queues resolve to expected targets.
- Routing Flip Simulation - Validate Heritage -> NGDC routing flip without real traffic.
- Blue/Green Alias Test - Confirm alias behaviour across dual destinations.

Security & Access Control Tests:
- CHLAUTH Mapping Test - Validate allow/deny rules and MCAUSER mapping.
- Access Rights Test - Confirm correct permissions for synthetic put/get operations.
- TLS Enforcement Test - Ensure only secure ciphers work and weak ciphers fail.

Fallback & Rollback Tests:
- Rollback Alias Flip Test - Flip routing back to Heritage and confirm correct flow.
- Legacy Channel Reactivation Test - Ensure old channels can still activate if rollback is required.
- State Consistency Diff Test - Compare pre- vs post-migration definitions for drift detection.

Monitoring & Observability Tests:
- Synthetic Heartbeat Messages - Periodic probe messages for health verification.
- MQ Event Feed Test - Validate queue and channel event message flow correctly.
- Alert Validation Test - Trigger synthetic warnings to confirm alerting paths.

Load Balancer & DNS Tests:
- AVI Pool Failover Test - Disable a pool member and ensure VIP still routes correctly.
- DNS Resolution Test - Confirm NGDC aliases resolve properly for applications.
- Synthetic MQ Client Connection Test - MQ client connects through VIP using TLS handshake.
