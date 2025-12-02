import com.admanager.util.PasswordUtil;

public class TestPassword {
    public static void main(String[] args) {
        String username = "boss";
        String inputPassword = "boss888";
        String storedPassword = "669f88b1751b1d6d";
        
        System.out.println("测试密码验证:");
        System.out.println("用户名: " + username);
        System.out.println("输入密码: " + inputPassword);
        System.out.println("存储密码: " + storedPassword);
        
        boolean result = PasswordUtil.verifyPasswordWithUsername(inputPassword, storedPassword, username);
        System.out.println("验证结果: " + result);
        
        // 测试加密
        try {
            String encrypted = PasswordUtil.encrypt(username, inputPassword, PasswordUtil.getStaticSalt());
            System.out.println("加密结果: " + encrypted);
            System.out.println("是否匹配: " + storedPassword.equalsIgnoreCase(encrypted));
        } catch (Exception e) {
            System.err.println("加密失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
