package com.um.springbootprojstructure.user;

import java.util.List;
import java.util.Optional;

public interface UserService {

    User createUser(String username, String email, String passwordHash);

    User getUser(long id);

    User getUserByPublicRef(String publicRef);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    List<User> listUsers();

    User updateUser(long id, String email, String passwordHash, AccountStatus status, UserRole role);

    void deleteUser(long id);
}

