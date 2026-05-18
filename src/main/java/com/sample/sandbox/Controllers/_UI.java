// package com.sample.sandbox.Controllers;

// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.RestController;

// @RestController
// public class UI {
//     // =========================================================
//     // 🖥 UI
//     // =========================================================
//     @GetMapping("/")
//     public String ui() {
//         return """
//         <html>
//         <head>
//         <title>MQ Synthetic Dashboard</title>
//         <style>
//         body { font-family: Arial; background:#111; color:#eee; padding:20px; }
//         button { margin:5px; padding:10px; }
//         pre { background:#222; padding:15px; border-radius:6px; }
//         </style>
//         </head>
//         <body>

//         <h2>MQ Synthetic Testing (MQ1 → MQ2)</h2>

//         <button onclick="call('/mq/config')">Init</button>
//         <button onclick="call('/mq/test/topology')">Topology</button>
//         <button onclick="call('/mq/test/e2e')">E2E</button>

//         <hr>

//         <button onclick="call('/mq/test/socket/mq1')">MQ1 Socket</button>
//         <button onclick="call('/mq/test/socket/mq2')">MQ2 Socket</button>

//         <hr>

//         <button onclick="call('/mq/pcf/mq1/channel')">PCF MQ1 Channel</button>
//         <button onclick="call('/mq/rest/mq2/queue')">REST MQ2 Queue</button>

//         <h3>Output</h3>
//         <pre id="out">Ready</pre>

//         <script>
//         async function call(url) {
//             document.getElementById("out").innerText = "Running...";
//             try {
//                 const res = await fetch(url);
//                 const text = await res.text();
//                 try {
//                     document.getElementById("out").innerText =
//                         JSON.stringify(JSON.parse(text), null, 2);
//                 } catch {
//                     document.getElementById("out").innerText = text;
//                 }
//             } catch (e) {
//                 document.getElementById("out").innerText = e;
//             }
//         }
//         </script>

//         </body>
//         </html>
//         """;
//     }
// }
