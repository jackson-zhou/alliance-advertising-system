import com.admanager.util.PasswordUtil;

public class JeecgPasswordTest {
    
    public static void main(String[] args) {
        System.out.println("=== 测试原始Jeecg密码算法 ===\n");
        
        // 测试原始Jeecg的测试用例
        PasswordUtil.testJeecgPassword();
        
        System.out.println("\n=== 测试数据库中的密码 ===\n");
        
        // 数据库中的密码哈希值
        String[] dbPasswords = {
            "3d118f3fc651c05e",  // admin (16位)
            "669f88b1751b1d6d",  // boss (16位)
            "991b46f41c5dd3cd",  // zhongyi (16位)
            "f0a1e421a27077dc",  // zongyi (16位)
            "926e956e02f2a1fac4aee7b6f212db54",  // dingyouyuansu (32位)
            "e89ebb2d53cc225e78f87ac4da4bea54",  // xinmeijinfeng (32位)
            "ef4ba20ee3859c0614db120495c72f7f",  // maocheng (32位)
            "d248d478c543948c383b4fca9fa176964bc2356f87e397b6"  // hengweichangxiang (48位)
        };
        
        String[] usernames = {
            "admin", "boss", "zhongyi", "zongyi", 
            "dingyouyuansu", "xinmeijinfeng", "maocheng", "hengweichangxiang"
        };
        
        // 常见密码
        String[] commonPasswords = {
            "123456", "admin", "password", "12345678", "qwerty",
            "boss", "zhongyi", "zongyi", "dingyouyuansu", 
            "xinmeijinfeng", "maocheng", "hengweichangxiang",
            "root", "123", "1", "a", ""
        };
        
        for (int i = 0; i < dbPasswords.length; i++) {
            String username = usernames[i];
            String dbPassword = dbPasswords[i];
            
            System.out.println("用户: " + username);
            System.out.println("数据库密码: " + dbPassword + " (长度: " + dbPassword.length() + ")");
            
            boolean found = false;
            
            // 尝试常见密码
            for (String testPassword : commonPasswords) {
                if (PasswordUtil.verifyPassword(testPassword, dbPassword)) {
                    System.out.println("✅ 找到密码! '" + testPassword + "'");
                    found = true;
                    break;
                }
            }
            
            if (!found) {
                System.out.println("❌ 未找到匹配的密码");
            }
            
            System.out.println();
        }
        
        System.out.println("=== 测试PBE加密 ===");
        try {
            String testPassword = "admin";
            byte[] salt = PasswordUtil.getStaticSalt();
            String encrypted = PasswordUtil.encrypt(testPassword, testPassword, salt);
            System.out.println("密码: " + testPassword);
            System.out.println("加密结果: " + encrypted);
            System.out.println("加密结果长度: " + encrypted.length());
        } catch (Exception e) {
            System.err.println("PBE加密测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
