package com.lwz.ads;

/**
 * @author liweizhou 2024/8/16
 */
public class ByteTest {
    
    public static void main(String[] args) {
        String hex = "73756c74223a203432392c22";
        byte[] bytes = hexStringToByteArray(hex);
        System.out.println(new String(bytes));
    }
    
    public static byte[] hexStringToByteArray(String hexString) {
        if (hexString == null || hexString.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid hex string");
        }
        byte[] bytes = new byte[hexString.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int index = i * 2;
            int value = Integer.parseInt(hexString.substring(index, index + 2), 16);
            bytes[i] = (byte) value;
        }
        return bytes;
    }
    
}
