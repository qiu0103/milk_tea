import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 无界缓存导致堆 OOM 的演示 / 修复对照。
 *
 * 泄漏原因：
 *   静态 Map 只 put 不淘汰 → 对象无法被 GC → 堆被撑满
 *   典型日志：java.lang.OutOfMemoryError: Java heap space
 *
 * 排查步骤：
 *   1. jstat -gcutil <pid> 1000
 *      → 老年代持续升高，Full GC 后几乎不降
 *   2. jmap -histo:live <pid> | head -30
 *      → [B (byte[]) 实例数/字节数异常大
 *   3. 打开 heap.hprof（MAT → Leak Suspects / Dominator Tree）
 *      → Path to GC Roots 指向 OomLeakDemo.CACHE
 *
 * 运行（故意把堆调小，方便复现）：
 *   cd backend/src/main/java
 *   javac -encoding UTF-8 OomLeakDemo.java
 *   java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./heap.hprof OomLeakDemo
 *
 * 修复后应打印 done 并正常退出，且不会生成 heap.hprof。
 * 要复现 OOM：注释掉下面的 LinkedHashMap，改回 HashMap 那一行。
 */
public class OomLeakDemo {
    private static final int ENTRY_BYTES = 1024 * 1024; // 每条 1MB
    private static final int TOTAL = 200;               // 共写入约 200MB，远超 -Xmx64m
    private static final int MAX_ENTRIES = 16;

    // 修复前：无界缓存，只增不减 → OOM
//     private static final Map<Integer, byte[]> CACHE = new HashMap<>();

    // 修复后：LRU，最多保留 16 条（约 16MB），超出淘汰最旧条目
    private static final Map<Integer, byte[]> CACHE = new LinkedHashMap<>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, byte[]> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    public static void main(String[] args) {
        boolean lru = CACHE.getClass() != HashMap.class;
        System.out.println("maxHeap=" + (Runtime.getRuntime().maxMemory() / 1024 / 1024) + "MB"
                + ", mode=" + (lru ? "lru(fixed)" : "unbounded(leak)"));

        for (int i = 0; i < TOTAL; i++) {
            CACHE.put(i, new byte[ENTRY_BYTES]);
            if (i % 20 == 0 || i == TOTAL - 1) {
                long used = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024 / 1024;
                System.out.println("put=" + (i + 1)
                        + ", cacheSize=" + CACHE.size()
                        + ", usedHeap≈" + used + "MB");
            }
        }
        System.out.println("done, cacheSize=" + CACHE.size());
    }
}
