import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

// Multi-threaded benchmark client used to stress-test the TCP echo server
public class LoadTestClient {
    public static void main(String[] args) throws InterruptedException {
        // Parse command-line arguments or fall back to default test parameters
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 5000;
        int numClients = (args.length > 2) ? Integer.parseInt(args[2]) : 50;
        int numMessages = (args.length > 3) ? Integer.parseInt(args[3]) : 1000;

        // Record start time to measure total benchmark duration
        long startTime = System.currentTimeMillis();
        Thread[] threads = new Thread[numClients];

        // Spawn and start one thread per simulated client
        for (int i = 0; i < numClients; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                // Open socket and I/O streams using try-with-resources for automatic closing
                try (Socket socket = new Socket(host, port);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                    // Read and discard the server's initial welcome message
                    in.readLine();

                    // Send the configured number of messages and wait for each echo response
                    for (int m = 0; m < numMessages; m++) {
                        out.println("Client-" + id + "-msg-" + m);
                        in.readLine();
                    }

                    // Signal the server to close this client's session cleanly
                    out.println("quit");
                } catch (IOException e) {
                    System.err.println("Load client " + id + " error: " + e.getMessage());
                }
            });
            threads[i].start();
        }

        // Wait for all simulated client threads to complete before stopping the timer
        for (Thread t : threads) {
            t.join();
        }

        // Calculate and display total elapsed time
        long duration = System.currentTimeMillis() - startTime;
        System.out.println("Finished " + numClients + " clients x " + numMessages
                + " messages in " + duration + " ms");
    }
}