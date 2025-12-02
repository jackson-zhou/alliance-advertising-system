import com.admanager.util.PasswordUtil;

public class BossPasswordTest {
    
    public static void main(String[] args) {
        System.out.println("=== 验证boss密码 ===\n");
        
        String username = "boss";
        String testPassword = "boss888";
        String dbPassword = "669f88b1751b1d6d";
        
        System.out.println("用户名: " + username);
        System.out.println("测试密码: " + testPassword);
        System.out.println("数据库密码: " + dbPassword);
        System.out.println("数据库密码长度: " + dbPassword.length());
        
        System.out.println("\n=== 生成各种哈希值 ===");
        
        // MD5哈希
        String md5Hash = PasswordUtil.md5(testPassword);
        System.out.println("MD5: " + md5Hash);
        System.out.println("MD5前16位: " + md5Hash.substring(0, 16));
        System.out.println("MD5后16位: " + md5Hash.substring(16, 32));
        
        // PBE加密测试
        try {
            byte[] salt = PasswordUtil.getStaticSalt();
            String pbeEncrypted = PasswordUtil.encrypt(testPassword, testPassword, salt);
            System.out.println("PBE加密: " + pbeEncrypted);
            System.out.println("PBE长度: " + pbeEncrypted.length());
            
            // 尝试不同的组合
            String pbeWithUsername = PasswordUtil.encrypt(testPassword, username, salt);
            System.out.println("PBE(密码,用户名): " + pbeWithUsername);
            
            String pbeWithBoss = PasswordUtil.encrypt(testPassword, "boss", salt);
            System.out.println("PBE(密码,boss): " + pbeWithBoss);
            
        } catch (Exception e) {
            System.err.println("PBE加密失败: " + e.getMessage());
        }
        
        System.out.println("\n=== 验证结果 ===");
        boolean isValid = PasswordUtil.verifyPassword(testPassword, dbPassword);
        System.out.println("密码验证结果: " + isValid);
        
        // 尝试其他可能的密码
        System.out.println("\n=== 尝试其他密码 ===");
        String[] otherPasswords = {
            "boss", "888", "boss123", "123boss", "boss666", "666boss",
            "admin", "123456", "password", "boss888", "888boss"
        };
        
        for (String pwd : otherPasswords) {
            if (PasswordUtil.verifyPassword(pwd, dbPassword)) {
                System.out.println("✅ 找到匹配密码: '" + pwd + "'");
            }
        }
    }
}
