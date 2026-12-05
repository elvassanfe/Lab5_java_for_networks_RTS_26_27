// Demonstrates creating threads by extending the Thread class and inspecting thread lifecycle states
public class ThreadTest extends Thread {
    // Each ThreadTest instance has its own independent counter
    private int counter = 0;

    @Override
    public void run() {
        // Run continuously until the thread is interrupted
        while (true) {
            System.out.println(getName() + ": " + counter++);
            try {
                // Pause execution for 100 milliseconds
                sleep(100);
            } catch (InterruptedException e) {
                // Exit the run() method cleanly when an interrupt signal is received
                return;
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        // Instantiate three separate thread objects (currently in NEW state)
        ThreadTest t1 = new ThreadTest();
        ThreadTest t2 = new ThreadTest();
        ThreadTest t3 = new ThreadTest();

        // Check thread state before starting (expected: NEW)
        System.out.println("t1 state before start(): " + t1.getState());

        // Start all three threads concurrently
        t1.start();
        t2.start();
        t3.start();

        // Check thread state immediately after starting (expected: RUNNABLE)
        System.out.println("t1 state just after start(): " + t1.getState());

        // Let the threads execute for 350 ms, then interrupt t1 and wait for it to finish
        Thread.sleep(350);
        t1.interrupt();
        t1.join(); // Block the main thread until t1 terminates
        System.out.println("t1 state after interrupt() and join(): " + t1.getState()); // Expected: TERMINATED

        // Interrupt the remaining threads so the JVM can exit cleanly
        t2.interrupt();
        t3.interrupt();
    }
}