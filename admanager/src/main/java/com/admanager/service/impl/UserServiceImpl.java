package com.admanager.service.impl;

import com.admanager.entity.User;
import com.admanager.service.UserService;
import com.admanager.util.PasswordUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;

@Service
public class UserServiceImpl implements UserService {

    private final JdbcTemplate jdbcTemplate;

    public UserServiceImpl(@Qualifier("almondsJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public User authenticate(String username, String password) {
        try {
            String sql = "SELECT * FROM t_s_base_user WHERE username = ?";
            User user = jdbcTemplate.queryForObject(sql, new UserRowMapper(), username);
            if (user != null && user.isActive()) {
                // 调试日志：打印库中密码与多种校验尝试
                System.out.println("[AUTH] 尝试登录用户: " + username);
                System.out.println("[AUTH] 数据库存储密码: " + user.getPassword());
                try {
                    String enc1 = PasswordUtil.encrypt(username, password, PasswordUtil.getStaticSalt());
                    System.out.println("[AUTH] encrypt(username,inputPassword) = " + enc1);
                } catch (Exception ignore) {}
                try {
                    String enc2 = PasswordUtil.encrypt(password, username, PasswordUtil.getStaticSalt());
                    System.out.println("[AUTH] encrypt(inputPassword,username) = " + enc2);
                } catch (Exception ignore) {}

                if (PasswordUtil.verifyPasswordWithUsername(password, user.getPassword(), username)) {
                    System.out.println("用户认证成功: " + username);
                    return user;
                } else {
                    System.out.println("密码验证失败: " + username);
                }
            } else {
                System.out.println("[AUTH] 用户不存在或未激活: " + username);
            }
        } catch (Exception e) {
            System.err.println("用户认证异常: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    private static class UserRowMapper implements RowMapper<User> {
        @Override
        public User mapRow(@org.springframework.lang.NonNull ResultSet rs, int rowNum) throws SQLException {
            User user = new User();
            user.setId(rs.getString("ID"));
            user.setUsername(rs.getString("username"));
            user.setPassword(rs.getString("password"));
            user.setRealname(rs.getString("realname"));
            user.setStatus(rs.getShort("status"));
            return user;
        }
    }
}
