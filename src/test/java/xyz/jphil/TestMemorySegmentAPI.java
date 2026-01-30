package xyz.jphil;

import java.lang.foreign.*;

public class TestMemorySegmentAPI {
    public static void main(String[] args) {
        // Test which reinterpret API is available
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment test = arena.allocate(8);
            System.out.println("Testing MemorySegment.ofAddress().reinterpret() API:");
            
            // Method 1: reinterpret(long)
            try {
                MemorySegment seg = MemorySegment.ofAddress(test.address()).reinterpret(8);
                System.out.println("✓ reinterpret(long) works");
            } catch (Throwable e) {
                System.out.println("✗ reinterpret(long) failed: " + e.getMessage());
            }
            
            // Method 2: reinterpret(Arena, cleanup)
            try {
                MemorySegment seg = MemorySegment.ofAddress(test.address()).reinterpret(arena, x -> {});
                System.out.println("✓ reinterpret(Arena, cleanup) works");
            } catch (Throwable e) {
                System.out.println("✗ reinterpret(Arena, cleanup) failed: " + e.getMessage());
            }
        }
    }
}
