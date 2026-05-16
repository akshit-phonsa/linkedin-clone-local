package com.example.linkedin.user_service.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    // Hash the password for the first Time
    public static String hashPassword(String plainTextPassword){
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt());
    }

    // Check that the plain text password matches a previously hashed one
    public static boolean checkPassword(String plainTextPassword, String hashedPassword){
        return BCrypt.checkpw(plainTextPassword, hashedPassword);
    }
}
