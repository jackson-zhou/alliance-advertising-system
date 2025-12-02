import com.admanager.util.PasswordUtil;

public class BossPasswordAdvanced {
    
    public static void main(String[] args) {
        System.out.println("=== 高级boss密码分析 ===\n");
        
        String dbPassword = "669f88b1751b1d6d";
        System.out.println("目标密码: " + dbPassword);
        
        // 尝试更多密码变体
        String[] advancedPasswords = {
            "boss", "BOSS", "Boss", "bOSS", "boSS", "bosS",
            "888", "666", "999", "000", "123", "456", "789",
            "boss888", "888boss", "boss666", "666boss", "boss999", "999boss",
            "boss123", "123boss", "boss456", "456boss", "boss789", "789boss",
            "admin", "root", "user", "test", "guest", "demo",
            "password", "123456", "qwerty", "asdfgh", "zxcvbn",
            "bossadmin", "adminboss", "bossroot", "rootboss",
            "bossuser", "userboss", "bosstest", "testboss"
        };
        
        System.out.println("=== 尝试高级密码组合 ===\n");
        
        for (String pwd : advancedPasswords) {
            System.out.println("测试: '" + pwd + "'");
            
            // MD5分析
            String md5Hash = PasswordUtil.md5(pwd);
            String md5First16 = md5Hash.substring(0, 16);
            String md5Last16 = md5Hash.substring(16, 32);
            String md5Middle16 = md5Hash.substring(8, 24);
            
            // 检查各种截断
            if (md5First16.equalsIgnoreCase(dbPassword)) {
                System.out.println("  ✅ MD5前16位匹配: " + md5First16);
            }
            if (md5Last16.equalsIgnoreCase(dbPassword)) {
                System.out.println("  ✅ MD5后16位匹配: " + md5Last16);
            }
            if (md5Middle16.equalsIgnoreCase(dbPassword)) {
                System.out.println("  ✅ MD5中间16位匹配: " + md5Middle16);
            }
            
            // PBE分析
            try {
                byte[] salt = PasswordUtil.getStaticSalt();
                String pbeHash = PasswordUtil.encrypt(pwd, pwd, salt);
                String pbeWithBoss = PasswordUtil.encrypt(pwd, "boss", salt);
                String pbeWithAdmin = PasswordUtil.encrypt(pwd, "admin", salt);
                
                if (pbeHash.equalsIgnoreCase(dbPassword)) {
                    System.out.println("  ✅ PBE(密码,密码)匹配: " + pbeHash);
                }
                if (pbeWithBoss.equalsIgnoreCase(dbPassword)) {
                    System.out.println("  ✅ PBE(密码,boss)匹配: " + pbeWithBoss);
                }
                if (pbeWithAdmin.equalsIgnoreCase(dbPassword)) {
                    System.out.println("  ✅ PBE(密码,admin)匹配: " + pbeWithAdmin);
                }
                
            } catch (Exception e) {
                // 忽略PBE错误
            }
            
            // 检查部分匹配
            String dbLower = dbPassword.toLowerCase();
            String md5Lower = md5Hash.toLowerCase();
            
            // 检查是否有连续8位匹配
            for (int i = 0; i <= md5Lower.length() - 8; i++) {
                String segment8 = md5Lower.substring(i, i + 8);
                if (dbLower.contains(segment8)) {
                    System.out.println("  🔍 8位匹配: " + segment8 + " 在位置 " + i);
                }
            }
            
            // 检查是否有连续4位匹配
            for (int i = 0; i <= md5Lower.length() - 4; i++) {
                String segment4 = md5Lower.substring(i, i + 4);
                if (dbLower.contains(segment4)) {
                    System.out.println("  🔍 4位匹配: " + segment4 + " 在位置 " + i);
                }
            }
        }
        
        // 尝试反转和特殊处理
        System.out.println("\n=== 特殊处理尝试 ===");
        String testPwd = "boss888";
        String md5Hash = PasswordUtil.md5(testPwd);
        
        System.out.println("原始MD5: " + md5Hash);
        System.out.println("目标: " + dbPassword);
        
        // 尝试不同的截断位置
        for (int start = 0; start <= md5Hash.length() - 16; start++) {
            String segment = md5Hash.substring(start, start + 16);
            int matchCount = 0;
            
            for (int i = 0; i < 16; i++) {
                if (segment.charAt(i) == dbPassword.charAt(i)) {
                    matchCount++;
                }
            }
            
            if (matchCount >= 8) { // 至少8位匹配
                System.out.println("位置 " + start + ": " + segment + " (匹配 " + matchCount + " 位)");
            }
        }
    }
}
