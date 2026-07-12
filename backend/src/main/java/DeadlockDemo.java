/**
 * 线程死锁演示 / 修复对照。
 *
 * 死锁原因（jstack 会指向这两处）：
 *   worker-1: synchronized(A) -> synchronized(B)
 *   worker-2: synchronized(B) -> synchronized(A)   // 顺序相反，形成环
 *
 * 修复：统一全局加锁顺序，两边都先 A 后 B。
 *
 * 运行：
 *   cd backend/scratch
 *   javac DeadlockDemo.java
 *   java DeadlockDemo
 *
 * 修复后应打印 done 并正常退出；再用 jstack 不应再出现 Found deadlock。
 */
public class DeadlockDemo {
    private static final Object LOCK_A = new Object();
    private static final Object LOCK_B = new Object();

    public static void main(String[] args) throws InterruptedException {
        Thread t1 = new Thread(() -> {
            // 顺序：A -> B
            synchronized (LOCK_A) {
                System.out.println(Thread.currentThread().getName() + " got A, want B");
                sleep(100);
                synchronized (LOCK_B) {
                    System.out.println(Thread.currentThread().getName() + " got B");
                }
            }
        }, "worker-1");

        Thread t2 = new Thread(() -> {
            // 修复前（会死锁）：先 B 再 A
            // synchronized (LOCK_B) {
            //     System.out.println(... + " got B, want A");
            //     sleep(100);
            //     synchronized (LOCK_A) { ... }
            // }

            // 修复后：与 worker-1 相同，先 A 再 B
            synchronized (LOCK_A) {
                System.out.println(Thread.currentThread().getName() + " got A, want B");
                sleep(100);
                synchronized (LOCK_B) {
                    System.out.println(Thread.currentThread().getName() + " got B");
                }
            }
        }, "worker-2");

        t1.start();
        t2.start();
        t1.join();
        t2.join();
        System.out.println("done");
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
