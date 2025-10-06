package com.saudi.authserver.service;

import com.saudi.authserver.model.UserEntity;
import com.saudi.authserver.model.UserRequest;

public interface UserService {
    UserEntity createUser(UserRequest userRequest, String requestingUser);
    UserEntity updateUser(String username, UserRequest userRequest, String requestingUser);
    void deleteUser(String username, String requestingUser);
}