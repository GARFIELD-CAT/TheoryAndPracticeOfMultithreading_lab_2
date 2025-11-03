package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.concurrent.TimeUnit;

@SpringBootApplication
public class DemoApplication {
    private static final Object monitor = new Object();

    private static void printThreadStates(Thread... threads) {
        for (Thread t : threads) {
            System.out.printf("[%s]: Состояние = %s%n", t.getName(), t.getState());
        }
    }

    public static void main(String[] args) throws InterruptedException {
        SpringApplication.run(DemoApplication.class, args);
        System.out.println("ok");

        System.out.println("Начало работы программы состояний потоков");

        Thread waitingThread = new Thread(new WaitingRunnable(), "Thread_Runnable_Waiting");
        Thread blockedThread = new Thread(new BlockedRunnable(), "Thread_Blocked");
        Thread timedWaitingThread = new Thread(new TimedWaitingRunnable(), "Thread_TimedWaiting");

        System.out.println("\nНачальная проверка состояний");
        printThreadStates(waitingThread, blockedThread, timedWaitingThread);
        System.out.println();

        // Запуск всех потоков
        waitingThread.start();
        blockedThread.start();
        timedWaitingThread.start();

        // Даем потокам время перейти в нужные состояния
        TimeUnit.SECONDS.sleep(1);

        // Демонстрация состояний
        System.out.println("\nПромежуточная проверка состояний (После 1 секунды)");
        printThreadStates(waitingThread, blockedThread, timedWaitingThread);

        // Разблокировка потока WAITING
        System.out.println("\n[MAIN]: Уведомление потока 'Thread_Runnable_Waiting'...");
        synchronized (monitor) {
            monitor.notify();
        }

        // Ждем, пока поток WAITING завершится
        waitingThread.join(100);

        // Ждем, пока поток TIMED_WAITING завершит сон
        timedWaitingThread.join(100);

        // Блокированный поток завершит работу, когда 'blockedThread.run()' закончится.
        blockedThread.join();

        // Даем немного времени для завершения
        TimeUnit.SECONDS.sleep(5);

        System.out.println("\nФинальная проверка состояний");
        printThreadStates(waitingThread, blockedThread, timedWaitingThread);

        System.out.println("\nПрограмма завершена");
    }

    static class WaitingRunnable implements Runnable {
        @Override
        public void run() {
            System.out.printf("[%s]: Состояние = %s (Старт)%n", Thread.currentThread().getName(), Thread.currentThread().getState());

            synchronized (monitor) {
                try {
                    System.out.printf("[%s]: Состояние = %s (Переход в WAITING, ожидание monitor.notify())...%n",
                            Thread.currentThread().getName(), Thread.currentThread().getState());
                    monitor.wait(); // Переходит в WAITING

                    System.out.printf("[%s]: Состояние = %s (Пробуждение и переход в RUNNABLE)%n",
                            Thread.currentThread().getName(), Thread.currentThread().getState());

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            System.out.printf("[%s]: Состояние = %s (Выход из synchronized)%n", Thread.currentThread().getName(), Thread.currentThread().getState());
            // Поток завершается здесь -> TERMINATED
        }
    }

    static class BlockedRunnable implements Runnable {
        @Override
        public void run() {
            // 1. Захватываем монитор немедленно
            synchronized (monitor) {
                System.out.printf("[%s]: Состояние = %s (Монитор захвачен, удерживаем на 3 секунды)%n", Thread.currentThread().getName(), Thread.currentThread().getState());
                try {
                    // Удерживаем монитор достаточно долго, чтобы второй поток успел заблокироваться
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            } // Монитор освобождается
            System.out.printf("[%s]: Состояние = %s (Завершение работы)%n", Thread.currentThread().getName(), Thread.currentThread().getState());
        }
    }

    static class TimedWaitingRunnable implements Runnable {
        @Override
        public void run() {
            System.out.printf("[%s]: Состояние = %s (Старт)%n", Thread.currentThread().getName(), Thread.currentThread().getState());
            try {
                System.out.printf("[%s]: Состояние = %s (Переход в TIMED_WAITING на 2 секунды через sleep())...%n",
                        Thread.currentThread().getName(), Thread.currentThread().getState());
                Thread.sleep(2000); // Переходит в TIMED_WAITING

                System.out.printf("[%s]: Состояние = %s (Пробуждение из sleep(), переход в RUNNABLE)%n",
                        Thread.currentThread().getName(), Thread.currentThread().getState());
            } catch (InterruptedException e) {
                System.out.printf("[%s]: Прерван во сне.%n", Thread.currentThread().getName());
            }
            // Поток завершается здесь -> TERMINATED
        }
    }
}
