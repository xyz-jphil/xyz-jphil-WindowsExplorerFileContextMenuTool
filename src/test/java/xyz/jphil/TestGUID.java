package xyz.jphil;

import java.lang.foreign.*;

public class TestGUID {
    static byte[] parseGUID(String guid) {
        guid = guid.replace("{", "").replace("}", "").replace("-", "");
        byte[] result = new byte[16];
        for (int i = 0; i < 16; i++) {
            result[i] = (byte) Integer.parseInt(guid.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
    
    public static void main(String[] args) {
        byte[] guid = parseGUID("{000214E6-0000-0000-C000-000000000046}");
        System.out.println("Parsed GUID bytes:");
        for (int i = 0; i < guid.length; i++) {
            System.out.printf("%02X ", guid[i] & 0xFF);
            if ((i + 1) % 4 == 0) System.out.println();
        }
        
        System.out.println("\nExpected GUID for IID_IShellFolder:");
        System.out.println("E6 14 02 00");  // DWORD (little-endian)
        System.out.println("00 00");        // WORD
        System.out.println("00 00");        // WORD  
        System.out.println("C0 00 00 00 00 00 00 46"); // BYTE[8]
    }
}
