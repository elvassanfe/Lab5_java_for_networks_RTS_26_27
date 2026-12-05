import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;

// Dedicated worker thread that handles communication with a single connected TCP client
public class ConnectionThread extends Thread {
    private Socket clientSocket;
    private int clientId;
    private BufferedReader in;
    private PrintWriter out;

    public ConnectionThread(Socket clientSocket, int clientId) {
        // Store the client's socket connection and assigned unique ID
        this.clientSocket = clientSocket;
        this.clientId = clientId;

        // Assign a descriptive name to this thread for easier debugging and monitoring
        setName("ClientHandler-" + clientId);
    }

    @Override
    public void run() {
        // Atomically increment the server's active client count
        MultithreadedTCPServer.activeClients.incrementAndGet();

        // Log the connection timestamp, client ID, and remote IP/port
        System.out.println("[" + LocalDateTime.now() + "] Client " + clientId
                + " connected from " + clientSocket.getRemoteSocketAddress());
        try {
            // Initialize text-based input and auto-flushing output streams over the socket
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);

            // Send an initial greeting containing the assigned client ID
            out.println("Welcome! Your client ID is " + clientId);

            // Continuously read lines from the client until they send "quit" or disconnect (readLine returns null)
            String line;
            while ((line = in.readLine()) != null) {
                // Atomically increment the total number of messages processed by the server
                MultithreadedTCPServer.totalMessages.incrementAndGet();

                if ("quit".equalsIgnoreCase(line.trim())) {
                    out.println("Goodbye client " + clientId);
                    break;
                }

                // Log the received message on the server and echo it back to the client
                System.out.println("[Client " + clientId + "] " + line);
                out.println("Echo: " + line);
            }
        } catch (IOException e) {
            System.err.println("Client " + clientId + " error: " + e.getMessage());
        } finally {
            // Always release network resources and update metrics when the session ends
            cleanup();
        }
    }

    private void cleanup() {
        // Close input/output streams and the client socket safely
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing resources for client " + clientId + ": " + e.getMessage());
        }
        System.out.println("[" + LocalDateTime.now() + "] Client " + clientId + " disconnected.");

        // Atomically decrement active clients and log updated server statistics
        MultithreadedTCPServer.activeClients.decrementAndGet();
        System.out.println("[" + LocalDateTime.now() + "] Client " + clientId
                + " disconnected. Active clients: " + MultithreadedTCPServer.activeClients
                + ", Total messages: " + MultithreadedTCPServer.totalMessages.get());
        MultithreadedTCPServer.printThreadStats();
    }
}