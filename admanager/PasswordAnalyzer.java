import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class PasswordAnalyzer {
    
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
    
    public static String sha1(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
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
            throw new RuntimeException("SHA1算法不可用", e);
        }
    }
    
    public static void main(String[] args) {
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
            "xinmeijinfeng", "maocheng", "hengweichangxiang"
        };
        
        System.out.println("=== 密码分析 ===\n");
        
        for (int i = 0; i < dbPasswords.length; i++) {
            String username = usernames[i];
            String dbPassword = dbPasswords[i];
            
            System.out.println("用户: " + username);
            System.out.println("数据库密码: " + dbPassword + " (长度: " + dbPassword.length() + ")");
            
            // 尝试常见密码
            for (String testPassword : commonPasswords) {
                String md5Hash = md5(testPassword);
                String sha1Hash = sha1(testPassword);
                String sha1First16 = sha1Hash.substring(0, 16);
                String md5First16 = md5Hash.substring(0, 16);
                
                if (dbPassword.equalsIgnoreCase(md5Hash)) {
                    System.out.println("✅ 找到密码! " + testPassword + " (MD5)");
                } else if (dbPassword.equalsIgnoreCase(sha1Hash)) {
                    System.out.println("✅ 找到密码! " + testPassword + " (SHA1)");
                } else if (dbPassword.equalsIgnoreCase(sha1First16)) {
                    System.out.println("✅ 找到密码! " + testPassword + " (SHA1前16位)");
                } else if (dbPassword.equalsIgnoreCase(md5First16)) {
                    System.out.println("✅ 找到密码! " + testPassword + " (MD5前16位)");
                }
            }
            
            System.out.println();
        }
        
        System.out.println("=== 常见密码哈希值 ===\n");
        for (String password : commonPasswords) {
            String md5Hash = md5(password);
            String sha1Hash = sha1(password);
            
            System.out.println("密码: " + password);
            System.out.println("  MD5: " + md5Hash);
            System.out.println("  MD5前16位: " + md5Hash.substring(0, 16));
            System.out.println("  SHA1: " + sha1Hash);
            System.out.println("  SHA1前16位: " + sha1Hash.substring(0, 16));
            System.out.println();
        }
    }
}
