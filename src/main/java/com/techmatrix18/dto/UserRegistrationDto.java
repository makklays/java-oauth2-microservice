package com.techmatrix18.dto;

import com.techmatrix18.enums.Role;

import java.util.Set;

/**
 * User Registration
 *
 * @author Alexander Kuziv <makklays@gmail.com>
 * @company TechMatrix18
 * @version 0.0.1
 * @since 21.01.2026
 */

public record UserRegistrationDto(
        String username,
        String email,
        String password,
        String mobile,
        String gender,
        Set<Role> roles,
        Integer age)
{}

