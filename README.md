# Multithreaded TCP Server in Java (Lab 5)

![Java](https://img.shields.io/badge/Java-JDK%208%2B-orange.svg)
![Topic](https://img.shields.io/badge/Networks-TCP%20Sockets%20%26%20Concurrency-blue.svg)

A progressive implementation of concurrent TCP echo servers in Java, moving from basic thread lifecycle experiments to a **thread-per-client** server, thread-safe shared state using `AtomicInteger`, and a scalable **fixed thread pool** (`ExecutorService`) architecture with graceful shutdown and load benchmarking.

---

## Table of Contents

- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Compilation & Execution](#compilation--execution)
  - [1. Thread Fundamentals](#1-thread-fundamentals)
  - [2. Thread-per-Client Server](#2-thread-per-client-server)
  - [3. Fixed Thread Pool Server](#3-fixed-thread-pool-server)
  - [4. Load Testing & Benchmarking](#4-load-testing--benchmarking)
- [Architecture & Concurrency Findings](#architecture--concurrency-findings)

---

## Project Structure

```text
src/
├── ThreadTest.java               # Thread creation by extending Thread & lifecycle state checks
├── RunnableTest.java             # Thread creation by implementing Runnable
├── ConnectionThread.java         # Worker thread handling one client in the thread-per-client model
├── MultithreadedTCPServer.java   # Server spawning one dedicated ConnectionThread per client
├── ClientHandler.java            # Runnable client task executed by a fixed thread pool
├── ThreadPoolTCPServer.java      # Fixed-size ExecutorService TCP server with graceful shutdown
└── LoadTestClient.java           # Multi-threaded client simulator for race-condition and load tests
```

---

## Prerequisites

- **Java Development Kit (JDK) 8 or higher**
- Verify that your compiler and runtime versions match:
  ```bash
  java -version
  javac -version
  ```

---

## Compilation & Execution

Navigate to the `src` directory and compile all Java source files:

```bash
cd src
javac *.java
```

### 1. Thread Fundamentals
Run the standalone thread experiments to observe OS thread scheduling and lifecycle states (`NEW`, `RUNNABLE`, `TIMED_WAITING`, `TERMINATED`):

```bash
java ThreadTest
java RunnableTest
```

### 2. Thread-per-Client Server
Start the server on port `5000`:

```bash
java MultithreadedTCPServer 5000
```

- Each incoming connection is handed to a dedicated `ConnectionThread` (`ClientHandler-<id>`).
- The server assigns a sequential client ID, echoes incoming messages, and closes all streams and sockets inside a `finally` block when the client sends `quit` or disconnects.

### 3. Fixed Thread Pool Server
Start the thread-pool server by specifying the **port** and **pool size** (defaults to port `5000` and `10` worker threads):

```bash
java ThreadPoolTCPServer 5000 10
```

- **Task Queueing:** If more clients connect simultaneously than the pool size, extra connections wait in the `ExecutorService` work queue until an active client disconnects.
- **Graceful Shutdown:** Type `stop` in the server console and press `Enter` to close the `ServerSocket`, stop accepting new clients, and allow active handlers to finish via `awaitTermination()`.

### 4. Load Testing & Benchmarking
Run `LoadTestClient` against either server to simulate $N$ concurrent clients each sending $M$ messages:

```bash
# Usage: java LoadTestClient <host> <port> <numClients> <numMessages>
java LoadTestClient localhost 5000 200 1000
```

---

## Architecture & Concurrency Findings

### Fixing Race Conditions with `AtomicInteger`
When multiple worker threads update shared `int` counters (`activeClients` and `totalMessages`) simultaneously, standard `++` operations lose updates because read-modify-write is not atomic. Using `java.util.concurrent.atomic.AtomicInteger` (`incrementAndGet()` and `decrementAndGet()`) guarantees atomic updates and memory visibility across threads without lock contention.

### Thread-per-Client vs. Fixed Thread Pool (`N = 200` Clients)

| Metric | Thread-per-Client (`MultithreadedTCPServer`) | Fixed Thread Pool (`ThreadPoolTCPServer`, pool = 10) |
| :--- | :--- | :--- |
| **Active Threads** | Scales with active clients (~200+ threads) | Bounded to pool size + JVM/main threads (~12–13 threads) |
| **Memory Usage** | Higher (~1 MB native stack per thread) | Low and predictable regardless of connection bursts |
| **Execution Behavior** | Immediate service for few clients; higher OS context-switching overhead at scale | Reuses existing worker threads; prevents resource exhaustion under heavy load |
| **Recommended Use Case** | Small number of concurrent clients (~10) | High-concurrency servers (hundreds or thousands of clients) |
