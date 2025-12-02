package com.admanager.service;

import com.admanager.entity.User;

/**
 * Service interface for User management
 */
public interface UserService {
    
    /**
     * Authenticate user with username and password
     */
    User authenticate(String username, String password);
}
