package xyz.jphil.windows_explorer_context_menu_tool.internal;

import java.lang.foreign.*;
import java.nio.charset.StandardCharsets;

/**
 * Utility functions for Windows native API interactions.
 * This is an internal class not exposed to library users.
 */
public class WindowsNativeUtils {

    /**
     * Parse a Windows GUID string into its binary representation.
     * Windows GUID structure: {DWORD-WORD-WORD-BYTE[8]}
     * First 8 bytes are little-endian, last 8 bytes are big-endian.
     *
     * @param guid GUID string like "{000214E6-0000-0000-C000-000000000046}"
     * @return 16-byte array representing the GUID
     */
    public static byte[] parseGUID(String guid) {
        guid = guid.replace("{", "").replace("}", "").replace("-", "");
        byte[] result = new byte[16];

        // DWORD (4 bytes) - little endian
        result[0] = (byte) Integer.parseInt(guid.substring(6, 8), 16);
        result[1] = (byte) Integer.parseInt(guid.substring(4, 6), 16);
        result[2] = (byte) Integer.parseInt(guid.substring(2, 4), 16);
        result[3] = (byte) Integer.parseInt(guid.substring(0, 2), 16);

        // WORD (2 bytes) - little endian
        result[4] = (byte) Integer.parseInt(guid.substring(10, 12), 16);
        result[5] = (byte) Integer.parseInt(guid.substring(8, 10), 16);

        // WORD (2 bytes) - little endian
        result[6] = (byte) Integer.parseInt(guid.substring(14, 16), 16);
        result[7] = (byte) Integer.parseInt(guid.substring(12, 14), 16);

        // BYTE[8] - big endian (network order)
        for (int i = 0; i < 8; i++) {
            result[8 + i] = (byte) Integer.parseInt(guid.substring(16 + i * 2, 18 + i * 2), 16);
        }

        return result;
    }

    /**
     * Convert a Java string to a Windows wide string (UTF-16LE with null terminator).
     *
     * @param arena Memory arena for allocation
     * @param s String to convert
     * @return Memory segment containing the wide string
     */
    public static MemorySegment toWideString(Arena arena, String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_16LE);
        MemorySegment segment = arena.allocate(bytes.length + 2);
        segment.copyFrom(MemorySegment.ofArray(bytes));
        segment.setAtIndex(ValueLayout.JAVA_BYTE, bytes.length, (byte) 0);
        segment.setAtIndex(ValueLayout.JAVA_BYTE, bytes.length + 1, (byte) 0);
        return segment;
    }

    /**
     * Convert a Windows wide string (UTF-16LE) to a Java string.
     *
     * @param segment Memory segment containing the wide string
     * @return Converted Java string
     */
    public static String fromWideString(MemorySegment segment) {
        int i = 0;
        while (segment.getAtIndex(ValueLayout.JAVA_BYTE, i) != 0 ||
               segment.getAtIndex(ValueLayout.JAVA_BYTE, i + 1) != 0) {
            i += 2;
        }
        byte[] bytes = new byte[i];
        MemorySegment.copy(segment, ValueLayout.JAVA_BYTE, 0, bytes, 0, i);
        return new String(bytes, StandardCharsets.UTF_16LE);
    }

    private WindowsNativeUtils() {
        // Utility class, no instantiation
    }
}
