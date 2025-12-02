import com.admanager.util.PasswordUtil;

public class BossPasswordAnalyzer {
    
    public static void main(String[] args) {
        System.out.println("=== 详细分析boss密码 ===\n");
        
        String dbPassword = "669f88b1751b1d6d";
        System.out.println("数据库密码: " + dbPassword);
        System.out.println("密码长度: " + dbPassword.length());
        
        // 分析数据库密码的规律
        System.out.println("\n=== 分析数据库密码规律 ===");
        System.out.println("前8位: " + dbPassword.substring(0, 8));
        System.out.println("后8位: " + dbPassword.substring(8, 16));
        
        // 尝试不同的密码
        String[] testPasswords = {
            "boss", "888", "boss888", "888boss", "boss123", "123boss",
            "admin", "123456", "password", "root", "user", "test",
            "boss666", "666boss", "boss999", "999boss", "boss000", "000boss"
        };
        
        System.out.println("\n=== 尝试各种密码组合 ===");
        
        for (String pwd : testPasswords) {
            System.out.println("\n测试密码: '" + pwd + "'");
            
            // MD5分析
            String md5Hash = PasswordUtil.md5(pwd);
            System.out.println("  MD5: " + md5Hash);
            System.out.println("  MD5前16位: " + md5Hash.substring(0, 16));
            System.out.println("  MD5后16位: " + md5Hash.substring(16, 32));
            
            // 检查是否有匹配
            if (md5Hash.substring(0, 16).equalsIgnoreCase(dbPassword)) {
                System.out.println("  ✅ MD5前16位匹配!");
            }
            if (md5Hash.substring(16, 32).equalsIgnoreCase(dbPassword)) {
                System.out.println("  ✅ MD5后16位匹配!");
            }
            
            // PBE分析
            try {
                byte[] salt = PasswordUtil.getStaticSalt();
                String pbeHash = PasswordUtil.encrypt(pwd, pwd, salt);
                System.out.println("  PBE: " + pbeHash);
                
                if (pbeHash.equalsIgnoreCase(dbPassword)) {
                    System.out.println("  ✅ PBE匹配!");
                }
                
                // 尝试不同的PBE组合
                String pbeWithBoss = PasswordUtil.encrypt(pwd, "boss", salt);
                if (pbeWithBoss.equalsIgnoreCase(dbPassword)) {
                    System.out.println("  ✅ PBE(密码,boss)匹配!");
                }
                
            } catch (Exception e) {
                System.out.println("  PBE失败: " + e.getMessage());
            }
        }
        
        // 尝试反转和特殊处理
        System.out.println("\n=== 特殊处理分析 ===");
        String testPwd = "boss888";
        String md5Hash = PasswordUtil.md5(testPwd);
        
        // 尝试不同的截断和组合
        System.out.println("原始MD5: " + md5Hash);
        System.out.println("前16位: " + md5Hash.substring(0, 16));
        System.out.println("后16位: " + md5Hash.substring(16, 32));
        System.out.println("中间16位: " + md5Hash.substring(8, 24));
        
        // 检查是否有部分匹配
        String dbPwd = dbPassword.toLowerCase();
        String md5Lower = md5Hash.toLowerCase();
        
        System.out.println("\n部分匹配检查:");
        for (int i = 0; i <= md5Lower.length() - 16; i++) {
            String segment = md5Lower.substring(i, i + 16);
            if (segment.equals(dbPwd)) {
                System.out.println("  ✅ 位置 " + i + " 匹配: " + segment);
            }
        }
    }
}
