package org.example;

import java.util.Locale;
import java.util.SplittableRandom;

public class ParallelMonteCarloPi {

    private static final long ITERATIONS = 1_000_000_000L;
    private static final long SEED = 42L;

    public static void main(String[] args) throws InterruptedException {
        if (args.length != 1) {
            System.err.println("Usage: java ParallelMonteCarloPi <threads>");
            System.exit(1);
        }
        int threads = Integer.parseInt(args[0]);
        if (threads < 1) {
            System.err.println("Number of threads must be >= 1");
            System.exit(1);
        }

        long[] hits = new long[threads];
        Thread[] workers = new Thread[threads];

        long perThread = ITERATIONS / threads;
        long remainder = ITERATIONS % threads;

        long start = System.nanoTime();

        for (int i = 0; i < threads; i++) {
            final int id = i;
            // the last thread also takes the remainder
            final long count = perThread + (i == threads - 1 ? remainder : 0);
            workers[i] = new Thread(() -> {
                // own generator per thread: no shared state, no locks
                SplittableRandom rnd = new SplittableRandom(SEED + id);
                long local = 0;
                for (long n = 0; n < count; n++) {
                    double x = rnd.nextDouble();
                    double y = rnd.nextDouble();
                    if (x * x + y * y <= 1.0) {
                        local++;
                    }
                }
                hits[id] = local; // single write at the end
            });
            workers[i].start();
        }

        for (Thread t : workers) {
            t.join();
        }

        long total = 0;
        for (long h : hits) {
            total += h;
        }

        double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;
        double pi = 4.0 * total / ITERATIONS;

        System.out.println(String.format(Locale.US, "PI is %.5f", pi));
        System.out.println("THREADS " + threads);
        System.out.println(String.format(Locale.US, "ITERATIONS %,d", ITERATIONS));
        System.out.println(String.format(Locale.US, "TIME %.2fms", elapsedMs));
    }
}