package dev.matheus.authloginandregister.dtos;

import dev.matheus.authloginandregister.enums.Roles;

public record RegisterDto(String username, String password, Roles role) {
}
