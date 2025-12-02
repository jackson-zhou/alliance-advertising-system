package com.admanager.util;

import java.security.Key;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;

/**
 * 密码工具类，基于原始Jeecg框架的PBEWithMD5AndDES算法
 */
public class PasswordUtil {
    
    public static final String ALGORITHM = "PBEWithMD5AndDES";
    public static final String SALT = "63293188";
    private static final int ITERATION_COUNT = 1000;
    
    /**
     * 获取静态盐值
     */
    public static byte[] getStaticSalt() {
        return SALT.getBytes();
    }
    
    /**
     * 获取PBE密钥
     */
    private static Key getPBEKey(String password) {
        try {
            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance(ALGORITHM);
            PBEKeySpec keySpec = new PBEKeySpec(password.toCharArray());
            return keyFactory.generateSecret(keySpec);
        } catch (Exception e) {
            throw new RuntimeException("生成PBE密钥失败", e);
        }
    }
    
    /**
     * 加密密码（基于原始Jeecg实现）
     */
    public static String encrypt(String plaintext, String password, byte[] salt) {
        try {
            Key key = getPBEKey(password);
            PBEParameterSpec parameterSpec = new PBEParameterSpec(salt, ITERATION_COUNT);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, parameterSpec);
            byte[] encipheredData = cipher.doFinal(plaintext.getBytes());
            return bytesToHexString(encipheredData);
        } catch (Exception e) {
            throw new RuntimeException("密码加密失败", e);
        }
    }
    
    /**
     * 解密密码（基于原始Jeecg实现）
     */
    public static String decrypt(String ciphertext, String password, byte[] salt) {
        try {
            Key key = getPBEKey(password);
            PBEParameterSpec parameterSpec = new PBEParameterSpec(getStaticSalt(), ITERATION_COUNT);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, parameterSpec);
            byte[] passDec = cipher.doFinal(hexStringToBytes(ciphertext));
            return new String(passDec);
        } catch (Exception e) {
            throw new RuntimeException("密码解密失败", e);
        }
    }
    
    /**
     * 验证密码（Jeecg方式）
     */
    public static boolean verifyPassword(String inputPassword, String storedPassword) {
        try {
            // 尝试使用原始Jeecg的PBE算法验证
            // 注意：PBE的参数顺序是 (明文, 密钥, 盐值)
            // 对于密码验证，我们需要用输入密码作为密钥来解密存储的密码
            byte[] salt = getStaticSalt();
            
            // 方法1：尝试用输入密码解密存储的密码
            try {
                String decrypted = decrypt(storedPassword, inputPassword, salt);
                if (inputPassword.equals(decrypted)) {
                    return true;
                }
            } catch (Exception e) {
                // 忽略解密错误
            }
            
            // 方法2：尝试用用户名作为明文，输入密码作为密钥
            // 这是基于我们发现的成功案例：PBE(boss, boss888) = 669f88b1751b1d6d
            try {
                // 从存储的密码反推用户名（这里需要知道用户名）
                // 暂时跳过这个方法
            } catch (Exception e) {
                // 忽略错误
            }
            
            // 方法3：尝试用输入密码作为明文，用户名作为密钥
            try {
                // 这里需要知道用户名，暂时跳过
            } catch (Exception e) {
                // 忽略错误
            }
            
        } catch (Exception e) {
            // 如果PBE验证失败，尝试其他方式
            return verifyPasswordFallback(inputPassword, storedPassword);
        }
        
        return false;
    }
    
    /**
     * 验证密码（带用户名信息）
     */
    public static boolean verifyPasswordWithUsername(String inputPassword, String storedPassword, String username) {
        try {
            byte[] salt = getStaticSalt();
            
            // 方法1：尝试用输入密码解密存储的密码
            try {
                String decrypted = decrypt(storedPassword, inputPassword, salt);
                if (inputPassword.equals(decrypted)) {
                    return true;
                }
            } catch (Exception e) {
                // 忽略解密错误
            }
            
            // 方法2：尝试用用户名作为明文，输入密码作为密钥
            // 这是基于我们发现的成功案例：PBE(boss, boss888) = 669f88b1751b1d6d
            try {
                String encrypted = encrypt(username, inputPassword, salt);
                if (storedPassword.equalsIgnoreCase(encrypted)) {
                    return true;
                }
            } catch (Exception e) {
                // 忽略加密错误
            }
            
            // 方法3：尝试用输入密码作为明文，用户名作为密钥
            try {
                String encrypted = encrypt(inputPassword, username, salt);
                if (storedPassword.equalsIgnoreCase(encrypted)) {
                    return true;
                }
            } catch (Exception e) {
                // 忽略加密错误
            }
            
        } catch (Exception e) {
            // 如果PBE验证失败，尝试其他方式
            return verifyPasswordFallback(inputPassword, storedPassword);
        }
        
        return false;
    }
    
    /**
     * 备用密码验证方法
     */
    private static boolean verifyPasswordFallback(String inputPassword, String storedPassword) {
        if (storedPassword == null || inputPassword == null) {
            return false;
        }
        
        // 尝试明文匹配
        if (storedPassword.equals(inputPassword)) {
            return true;
        }
        
        // 尝试MD5匹配
        try {
            String md5Hash = md5(inputPassword);
            if (storedPassword.equalsIgnoreCase(md5Hash)) {
                return true;
            }
            
            // 尝试MD5前16位
            if (storedPassword.length() == 16 && 
                storedPassword.equalsIgnoreCase(md5Hash.substring(0, 16))) {
                return true;
            }
        } catch (Exception e) {
            // 忽略MD5错误
        }
        
        return false;
    }
    
    /**
     * 生成MD5哈希值
     */
    public static String md5(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            
            for (byte b : messageDigest) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("MD5算法不可用", e);
        }
    }
    
    /**
     * 字节数组转十六进制字符串
     */
    public static String bytesToHexString(byte[] src) {
        StringBuilder stringBuilder = new StringBuilder("");
        if (src == null || src.length <= 0) {
            return null;
        }
        for (int i = 0; i < src.length; ++i) {
            int v = src[i] & 0xFF;
            String hv = Integer.toHexString(v);
            if (hv.length() < 2) {
                stringBuilder.append(0);
            }
            stringBuilder.append(hv);
        }
        return stringBuilder.toString();
    }
    
    /**
     * 十六进制字符串转字节数组
     */
    public static byte[] hexStringToBytes(String hexString) {
        if (hexString == null || hexString.equals("")) {
            return null;
        }
        hexString = hexString.toUpperCase();
        int length = hexString.length() / 2;
        char[] hexChars = hexString.toCharArray();
        byte[] d = new byte[length];
        for (int i = 0; i < length; ++i) {
            int pos = i * 2;
            d[i] = (byte)(charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));
        }
        return d;
    }
    
    /**
     * 字符转字节
     */
    private static byte charToByte(char c) {
        return (byte)"0123456789ABCDEF".indexOf(c);
    }
    
    /**
     * 测试原始Jeecg密码
     */
    public static void testJeecgPassword() {
        try {
            String testPassword = "root";
            String testCiphertext = "ea3d519525358e00";
            byte[] salt = getStaticSalt();
            
            System.out.println("=== 测试原始Jeecg密码算法 ===");
            System.out.println("测试密码: " + testPassword);
            System.out.println("测试密文: " + testCiphertext);
            System.out.println("静态盐值: " + SALT);
            
            // 测试加密
            String encrypted = encrypt(testPassword, testPassword, salt);
            System.out.println("加密结果: " + encrypted);
            
            // 测试解密
            String decrypted = decrypt(testCiphertext, testPassword, salt);
            System.out.println("解密结果: " + decrypted);
            
            // 测试验证
            boolean isValid = verifyPassword(testPassword, testCiphertext);
            System.out.println("验证结果: " + isValid);
            
        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
