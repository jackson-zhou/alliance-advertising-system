package com.admanager.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * User entity representing system users
 */
@Entity
@Table(name = "t_s_base_user")
public class User {
    
    @Id
    @Column(name = "ID", length = 32)
    private String id;
    
    @Column(name = "username", nullable = false, length = 50)
    private String username;
    
    @Column(name = "password", length = 100)
    private String password;
    
    @Column(name = "realname", length = 50)
    private String realname;
    
    @Column(name = "status")
    private Short status;
    
    @Column(name = "departid", length = 32)
    private String departid;
    
    @Column(name = "delete_flag")
    private Short deleteFlag;
    
    @Column(name = "browser", length = 20)
    private String browser;
    
    @Column(name = "userkey", length = 200)
    private String userkey;
    
    @Column(name = "activitisync")
    private Short activitiSync;
    
    @Column(name = "signature", length = 3000)
    private byte[] signature;
    
    // Constructors
    public User() {}
    
    public User(String username, String realname, String password) {
        this.username = username;
        this.realname = realname;
        this.password = password;
    }
    
    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public String getRealname() { return realname; }
    public void setRealname(String realname) { this.realname = realname; }
    
    public Short getStatus() { return status; }
    public void setStatus(Short status) { this.status = status; }
    
    public String getDepartid() { return departid; }
    public void setDepartid(String departid) { this.departid = departid; }
    
    public Short getDeleteFlag() { return deleteFlag; }
    public void setDeleteFlag(Short deleteFlag) { this.deleteFlag = deleteFlag; }
    
    public String getBrowser() { return browser; }
    public void setBrowser(String browser) { this.browser = browser; }
    
    public String getUserkey() { return userkey; }
    public void setUserkey(String userkey) { this.userkey = userkey; }
    
    public Short getActivitiSync() { return activitiSync; }
    public void setActivitiSync(Short activitiSync) { this.activitiSync = activitiSync; }
    
    public byte[] getSignature() { return signature; }
    public void setSignature(byte[] signature) { this.signature = signature; }
    
    // Helper methods
    public String getFullName() {
        return realname != null ? realname : username;
    }
    
    public boolean isActive() {
        return status != null && status == 1;
    }
    
    @Override
    public String toString() {
        return "User{" +
                "id='" + id + '\'' +
                ", username='" + username + '\'' +
                ", realname='" + realname + '\'' +
                ", status=" + status +
                '}';
    }
}
