import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// TCP echo server using a fixed-size thread pool to bound resource consumption under high load
public class ThreadPoolTCPServer {
    // Thread-safe counters shared across all worker threads
    public static AtomicInteger activeClients = new AtomicInteger(0);
    public static AtomicInteger totalMessages = new AtomicInteger(0);

    private int port;
    private int poolSize;
    private int nextClientId = 0;
    private ServerSocket serverSocket;
    private ExecutorService threadPool;

    public ThreadPoolTCPServer(int port, int poolSize) {
        this.port = port;
        this.poolSize = poolSize;
    }

    public void launch() {
        // Create a fixed-size pool of reusable worker threads
        threadPool = Executors.newFixedThreadPool(poolSize);

        try {
            // Bind the server socket with a connection backlog of 500
            // Note: declaring a local variable here shadows the instance field 'this.serverSocket'
            ServerSocket serverSocket = new ServerSocket(port, 500);;
            System.out.println("ThreadPool server started on port " + port + " (pool size = " + poolSize + ")");

            // Start a background thread to listen for a "stop" command in the console
            startConsoleListener();

            // Continuously accept incoming client connections until the server socket is closed
            while (!serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    int clientId = ++nextClientId;
                    printThreadStats();

                    // Submit the client handling task to the thread pool queue
                    threadPool.execute(new ClientHandler(clientSocket, clientId));
                } catch (SocketException e) {
                    // Expected exception when serverSocket.close() is called to unblock accept()
                    if (serverSocket.isClosed()) {
                        System.out.println("Server socket closed, stopping accept loop.");
                    } else {
                        throw e;
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            // Shut down the thread pool gracefully when the server exits
            shutdownPool();
        }
    }

    private void startConsoleListener() {
        // Spawn a background thread to read admin commands from standard input
        Thread consoleThread = new Thread(() -> {
            try (BufferedReader console = new BufferedReader(new InputStreamReader(System.in))) {
                String cmd;
                while ((cmd = console.readLine()) != null) {
                    if ("stop".equalsIgnoreCase(cmd.trim())) {
                        System.out.println("Initiating graceful shutdown...");
                        serverSocket.close(); // Unblocks serverSocket.accept() in the main thread
                        break;
                    }
                }
            } catch (IOException e) {
                System.err.println("Console listener error: " + e.getMessage());
            }
        });
        // Mark as daemon so it does not prevent the JVM from exiting if other threads finish
        consoleThread.setDaemon(true);
        consoleThread.start();
    }

    private void shutdownPool() {
        if (threadPool != null && !threadPool.isShutdown()) {
            // Stop accepting new tasks while letting running tasks complete
            threadPool.shutdown();
            try {
                // Wait up to 30 seconds for existing client handlers to finish
                if (!threadPool.awaitTermination(30, TimeUnit.SECONDS)) {
                    System.out.println("Timeout elapsed; forcing shutdownNow()...");
                    threadPool.shutdownNow(); // Interrupt remaining active tasks
                }
            } catch (InterruptedException e) {
                threadPool.shutdownNow();
                Thread.currentThread().interrupt(); // Restore the interrupted status
            }
            System.out.println("Server shut down cleanly.");
        }
    }

    // Print active thread count and current JVM heap memory usage
    public static void printThreadStats() {
        Runtime runtime = Runtime.getRuntime();
        System.out.println("=== Thread statistics ===");
        System.out.println("Active threads: " + Thread.activeCount());
        System.out.println("Memory used: "
                + (runtime.totalMemory() - runtime.freeMemory()) / 1024 + " KB");
    }

    public static void main(String[] args) {
        // Parse optional port and pool size arguments (defaults: port 5000, pool size 10)
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 5000;
        int poolSize = (args.length > 1) ? Integer.parseInt(args[1]) : 10;
        new ThreadPoolTCPServer(port, poolSize).launch();
    }
}