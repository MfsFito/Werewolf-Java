package service;

public class PhaseTimer {
    private Thread timerThread;
    private volatile boolean running;
    private volatile int remainingSeconds;

    public PhaseTimer() {
        this.running = false;
        this.remainingSeconds = 0;
    }

    public synchronized void start(int durationSeconds, Runnable onTimeout) {
        stop();
        this.remainingSeconds = durationSeconds;
        this.running = true;

        timerThread = new Thread(() -> {
            while (running && remainingSeconds > 0) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    return;
                }
                if (!running) {
                    return;
                }
                remainingSeconds--;
            }

            if (running) {
                running = false;
                if (onTimeout != null) {
                    onTimeout.run();
                }
            }
        });
        timerThread.setDaemon(true);
        timerThread.start();
    }

    public synchronized void stop() {
        running = false;
        if (timerThread != null && timerThread != Thread.currentThread()) {
            timerThread.interrupt();
        }
        timerThread = null;
    }

    public int getRemainingSeconds() { return remainingSeconds; }

    public boolean isRunning() { return running; }
}
