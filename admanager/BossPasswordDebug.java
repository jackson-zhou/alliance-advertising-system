import com.admanager.util.PasswordUtil;

public class BossPasswordDebug {
    
    public static void main(String[] args) {
        System.out.println("=== 调试boss密码验证 ===\n");
        
        String username = "boss";
        String testPassword = "boss888";
        String dbPassword = "669f88b1751b1d6d";
        
        System.out.println("用户名: " + username);
        System.out.println("测试密码: " + testPassword);
        System.out.println("数据库密码: " + dbPassword);
        
        System.out.println("\n=== 步骤1: 测试PBE加密 ===");
        try {
            byte[] salt = PasswordUtil.getStaticSalt();
            System.out.println("静态盐值: " + new String(salt));
            System.out.println("盐值长度: " + salt.length);
            System.out.println("盐值十六进制: " + bytesToHex(salt));
            
            // 测试PBE加密
            String encrypted = PasswordUtil.encrypt(testPassword, testPassword, salt);
            System.out.println("PBE加密结果: " + encrypted);
            System.out.println("PBE结果长度: " + encrypted.length());
            
            // 测试PBE解密
            String decrypted = PasswordUtil.decrypt(encrypted, testPassword, salt);
            System.out.println("PBE解密结果: '" + decrypted + "'");
            System.out.println("解密是否成功: " + testPassword.equals(decrypted));
            
        } catch (Exception e) {
            System.err.println("PBE测试失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n=== 步骤2: 测试原始Jeecg用例 ===");
        try {
            // 测试原始Jeecg的已知用例
            String knownPassword = "root";
            String knownCiphertext = "ea3d519525358e00";
            byte[] salt = PasswordUtil.getStaticSalt();
            
            System.out.println("已知密码: " + knownPassword);
            System.out.println("已知密文: " + knownCiphertext);
            
            String decrypted = PasswordUtil.decrypt(knownCiphertext, knownPassword, salt);
            System.out.println("解密结果: '" + decrypted + "'");
            System.out.println("解密是否成功: " + knownPassword.equals(decrypted));
            
        } catch (Exception e) {
            System.err.println("原始用例测试失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n=== 步骤3: 尝试不同的PBE组合 ===");
        try {
            byte[] salt = PasswordUtil.getStaticSalt();
            
            // 尝试不同的PBE参数组合
            String[] combinations = {
                "boss888", "boss", "admin", "root", "user"
            };
            
            for (String pwd : combinations) {
                for (String key : combinations) {
                    try {
                        String encrypted = PasswordUtil.encrypt(pwd, key, salt);
                        System.out.println("PBE(" + pwd + ", " + key + ") = " + encrypted);
                        
                        if (encrypted.equalsIgnoreCase(dbPassword)) {
                            System.out.println("  ✅ 找到匹配!");
                        }
                    } catch (Exception e) {
                        // 忽略错误
                    }
                }
            }
            
        } catch (Exception e) {
            System.err.println("组合测试失败: " + e.getMessage());
        }
        
        System.out.println("\n=== 步骤4: 手动验证 ===");
        System.out.println("现在手动调用verifyPassword方法...");
        boolean result = PasswordUtil.verifyPassword(testPassword, dbPassword);
        System.out.println("verifyPassword结果: " + result);
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
