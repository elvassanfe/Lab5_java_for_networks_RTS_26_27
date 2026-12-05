import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;

// Runnable task representing a single client session, designed to be executed by a thread pool
public class ClientHandler implements Runnable {
    private Socket clientSocket;
    private int clientId;
    private BufferedReader in;
    private PrintWriter out;

    public ClientHandler(Socket clientSocket, int clientId) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;
    }

    @Override
    public void run() {
        // Rename the borrowed pool worker thread to reflect the client it is currently serving
        Thread.currentThread().setName("ClientHandler-" + clientId);

        // Atomically increment the active client counter and log the connection
        ThreadPoolTCPServer.activeClients.incrementAndGet();
        System.out.println("[" + LocalDateTime.now() + "] Client " + clientId
                + " connected from " + clientSocket.getRemoteSocketAddress());
        try {
            // Set up text input/output streams over the client socket
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            out.println("Welcome! Your client ID is " + clientId);

            // Echo incoming lines back to the client until "quit" is received or the stream closes
            String line;
            while ((line = in.readLine()) != null) {
                if ("quit".equalsIgnoreCase(line.trim())) {
                    out.println("Goodbye client " + clientId);
                    break;
                }
                ThreadPoolTCPServer.totalMessages.incrementAndGet();
                out.println("Echo: " + line);
            }
        } catch (IOException e) {
            System.err.println("Client " + clientId + " error: " + e.getMessage());
        } finally {
            // Ensure resources are closed and counters are decremented before returning the thread to the pool
            cleanup();
        }
    }

    private void cleanup() {
        // Close I/O streams and the client socket
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing resources: " + e.getMessage());
        }

        // Decrement active clients atomically and display updated server metrics
        int remaining = ThreadPoolTCPServer.activeClients.decrementAndGet();
        System.out.println("[" + LocalDateTime.now() + "] Client " + clientId
                + " disconnected. Active clients: " + remaining
                + ", Total messages: " + ThreadPoolTCPServer.totalMessages.get());
        MultithreadedTCPServer.printThreadStats();
    }
}