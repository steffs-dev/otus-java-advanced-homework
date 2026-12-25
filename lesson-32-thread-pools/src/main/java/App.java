import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class App {

    private static class CustomThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "Поток-" + counter.getAndIncrement());
            thread.setUncaughtExceptionHandler((t, e) ->
                    log.error("Uncaught exception in thread {}: {}", t.getName(), e.getMessage()));
            return thread;
        }
    }

    private static final Object lock = new Object();
    private static boolean isThread1Turn = true;

    private static void printDigitsAlternating(boolean isThread1) {
        String threadName = Thread.currentThread().getName();

        for (int cycle = 0; cycle < 2; cycle++) {
            for (int i = 1; i <= 10; i++) {
                printNumber(threadName, i, isThread1);
            }
            for (int i = 9; i >= 1; i--) {
                printNumber(threadName, i, isThread1);
            }
        }
    }

    private static void printNumber(String threadName, int number, boolean isThread1) {
        synchronized (lock) {
            while (isThread1Turn != isThread1) {
                try {
                    lock.wait();
                } catch (InterruptedException e) {
                    log.error("InterruptedException in thread {}: {}", threadName, e.getMessage());
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            System.out.print(threadName + ":" + number + " ");
            isThread1Turn = !isThread1Turn;
            lock.notify();
        }
    }

    public static void main(String[] args) {
        final int threadNum = 2;
        try (ExecutorService pool = Executors.newFixedThreadPool(threadNum, new CustomThreadFactory())) {
            for (int i = 1; i <= threadNum; i++) {
                final boolean isThread1 = (i == 1);
                pool.submit(() -> printDigitsAlternating(isThread1));
            }
        }
    }
}