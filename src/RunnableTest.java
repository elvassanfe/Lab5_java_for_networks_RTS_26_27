// Demonstrates creating threads by implementing the Runnable interface
public class RunnableTest implements Runnable {
    // Instance counter (not shared here since each Thread gets its own RunnableTest instance)
    private int counter = 0;

    @Override
    public void run() {
        // Loop until the executing thread is interrupted
        while (true) {
            // Retrieve the current thread's name via Thread.currentThread() since Runnable does not extend Thread
            System.out.println(Thread.currentThread().getName() + ": " + counter++);
            try {
                // Pause the current thread for 100 milliseconds
                Thread.sleep(100);
            } catch (InterruptedException e) {
                // Terminate execution if interrupted during sleep
                return;
            }
        }
    }

    public static void main(String[] args) {
        // Wrap two separate RunnableTest tasks inside Thread objects and start them
        new Thread(new RunnableTest()).start();
        new Thread(new RunnableTest()).start();
    }
}