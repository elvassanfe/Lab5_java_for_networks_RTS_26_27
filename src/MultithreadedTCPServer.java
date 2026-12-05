import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

// TCP echo server using a thread-per-client model (spawns a new Thread for every connection)
public class MultithreadedTCPServer {
    private int port;
    private int nextClientId = 0;

    // Non-thread-safe counters from earlier lab step (replaced by AtomicInteger below)
    // public static int activeClients = 0; public static int totalMessages = 0;

    // Thread-safe counters to prevent race conditions when multiple ConnectionThreads update them concurrently
    public static AtomicInteger activeClients = new AtomicInteger(0);
    public static AtomicInteger totalMessages = new AtomicInteger(0);

    public MultithreadedTCPServer(int port) {
        this.port = port;
    }

    public void launch() {
        // Open the server socket with a queue backlog of 500; auto-closed on exit
        try (ServerSocket serverSocket = new ServerSocket(port, 500);) {
            System.out.println("Multithreaded server started on port " + port);

            // Main server loop: wait for incoming connections indefinitely
            while (true) {
                Socket clientSocket = serverSocket.accept(); // Blocks until a client connects
                int clientId = ++nextClientId;

                // Spawn and start a dedicated thread to handle this client
                new ConnectionThread(clientSocket, clientId).start();
                printThreadStats();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "MultithreadedTCPServer{port=" + port + "}";
    }

    public static void main(String[] args) {
        // Use command-line port if provided, otherwise default to 5000
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 5000;
        new MultithreadedTCPServer(port).launch();
    }

    // Display active thread count and current JVM heap memory consumption
    public static void printThreadStats() {
        Runtime runtime = Runtime.getRuntime();
        System.out.println("=== Thread statistics ===");
        System.out.println("Active threads: " + Thread.activeCount());
        System.out.println("Memory used: "
                + (runtime.totalMemory() - runtime.freeMemory()) / 1024 + " KB");
    }
}