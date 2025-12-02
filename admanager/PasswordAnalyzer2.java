import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class PasswordAnalyzer2 {
    
    public static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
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
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5算法不可用", e);
        }
    }
    
    public static void main(String[] args) {
        // 针对16位密码进行更详细的分析
        String[] users16bit = {"admin", "boss", "zhongyi", "zongyi"};
        String[] passwords16bit = {
            "3d118f3fc651c05e",  // admin
            "669f88b1751b1d6d",  // boss  
            "991b46f41c5dd3cd",  // zhongyi
            "f0a1e421a27077dc"   // zongyi
        };
        
        // 扩展的密码列表
        String[] morePasswords = {
            "123456", "admin", "password", "12345678", "qwerty", "123123",
            "boss", "zhongyi", "zongyi", "root", "user", "test",
            "123", "1234", "12345", "a", "1", "2", "3", "abc", "aaa",
            "admin123", "boss123", "zhongyi123", "zongyi123",
            "", " ", "  ", "   ", "null", "NULL", "undefined"
        };
        
        System.out.println("=== 详细分析16位密码 ===\n");
        
        for (int i = 0; i < users16bit.length; i++) {
            String username = users16bit[i];
            String dbPassword = passwords16bit[i];
            
            System.out.println("用户: " + username);
            System.out.println("数据库密码: " + dbPassword);
            
            boolean found = false;
            
            // 尝试各种密码和算法组合
            for (String testPassword : morePasswords) {
                String md5Hash = md5(testPassword);
                
                // 尝试MD5的不同截断
                String md5First16 = md5Hash.substring(0, 16);
                String md5Last16 = md5Hash.substring(16, 32);
                String md5Middle16 = md5Hash.substring(8, 24);
                
                if (dbPassword.equalsIgnoreCase(md5First16)) {
                    System.out.println("✅ 找到密码! '" + testPassword + "' (MD5前16位)");
                    found = true;
                } else if (dbPassword.equalsIgnoreCase(md5Last16)) {
                    System.out.println("✅ 找到密码! '" + testPassword + "' (MD5后16位)");
                    found = true;
                } else if (dbPassword.equalsIgnoreCase(md5Middle16)) {
                    System.out.println("✅ 找到密码! '" + testPassword + "' (MD5中间16位)");
                    found = true;
                }
                
                // 尝试MD5+用户名的组合
                String combined1 = md5(testPassword + username);
                String combined2 = md5(username + testPassword);
                
                if (dbPassword.equalsIgnoreCase(combined1.substring(0, 16))) {
                    System.out.println("✅ 找到密码! '" + testPassword + "' (MD5(密码+用户名)前16位)");
                    found = true;
                } else if (dbPassword.equalsIgnoreCase(combined2.substring(0, 16))) {
                    System.out.println("✅ 找到密码! '" + testPassword + "' (MD5(用户名+密码)前16位)");
                    found = true;
                }
            }
            
            if (!found) {
                System.out.println("❌ 未找到匹配的密码");
            }
            
            System.out.println();
        }
        
        // 测试一些特殊情况
        System.out.println("=== 特殊测试 ===\n");
        
        // 测试空密码和简单字符
        String[] specialTests = {"", "1", "a", "admin", "123456"};
        for (String test : specialTests) {
            String md5Hash = md5(test);
            System.out.println("'" + test + "' -> MD5: " + md5Hash);
            System.out.println("  前16位: " + md5Hash.substring(0, 16));
            System.out.println("  后16位: " + md5Hash.substring(16, 32));
            System.out.println();
        }
    }
}
