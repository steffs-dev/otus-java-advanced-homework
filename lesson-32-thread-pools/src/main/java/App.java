import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class App {

    static ExecutorService createThreadPool(int threadNum) {
        return Executors.newFixedThreadPool(threadNum, new CustomThreadFactory());
    }


    static class CustomThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "Поток-" + counter.getAndIncrement());
            thread.setUncaughtExceptionHandler((t, e) ->
                    log.error("Uncaught exception in thread {}: {}", t.getName(), e.getMessage()));
            return thread;
        }
    }

    static final Object lock = new Object();
    static boolean isThread1Turn = true;

    static void printDigitsAlternating(boolean isThread1) {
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
                    lock.notifyAll();
                    return;
                }
            }

            System.out.print(threadName + ":" + number + " ");
            isThread1Turn = !isThread1Turn;
            lock.notify();
        }
    }

    static void runConcurrentPrinting(int threadNum) {
        try (ExecutorService pool = createThreadPool(threadNum)) {
            List<Future<?>> futures = submitTasks(threadNum,pool);
            awaitTasksCompletion(futures);
        }
    }
    static List<Future<?>> submitTasks(int threadNum, ExecutorService pool){
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 1; i <= threadNum; i++) {
            final boolean isThread1 = (i == 1);
            Future<?> future = pool.submit(() -> printDigitsAlternating(isThread1));
            futures.add(future);
        }
        return futures;
    }

    static void awaitTasksCompletion(List<Future<?>> futures){
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (ExecutionException e) {
                log.error("Exception in task: {}", e.getCause().getMessage(), e.getCause());
            }catch (InterruptedException e){
                log.error("Main thread has been interrupted while waiting a task completion");
            }
        }
    }

    public static void main(String[] args) {
        final int threadNum = 2;
        runConcurrentPrinting(threadNum);
    }
}