package dev.matheus.authloginandregister.controller;

import dev.matheus.authloginandregister.model.User;
import dev.matheus.authloginandregister.sevices.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PutMapping
    public ResponseEntity<String> updateUser(UUID uuid, User user){
        userService.updateUser(user, uuid);
        return ResponseEntity.status(HttpStatus.OK).body("User Updated");
    }

    @GetMapping("/{uuid}")
    public ResponseEntity<User> FindUserById(@PathVariable UUID uuid){
        return ResponseEntity.status(HttpStatus.FOUND).body(userService.findUserById(uuid));
    }

    @GetMapping()
    public ResponseEntity<List<User>> FindAllUsers(){
        return ResponseEntity.status(HttpStatus.FOUND).body(userService.findAllUsers());
    }
}
