package com.bank.user;

import com.bank.security.AuthPrincipal;
import com.bank.user.dto.AssignRoleRequest;
import com.bank.user.dto.CreateUserRequest;
import com.bank.user.dto.SetCommissionRequest;
import com.bank.user.dto.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@RequestBody CreateUserRequest request,
                                   @AuthenticationPrincipal AuthPrincipal caller) {
        return userService.createUser(request, caller);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public List<UserResponse> showAllUsers() {
        return userService.getAllUsers();
    }

    @PutMapping("/{userId}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse assignUserRole(@PathVariable Long userId,
                                       @RequestBody AssignRoleRequest request,
                                       @AuthenticationPrincipal AuthPrincipal caller) {
        return userService.assignRole(caller, userId, request);
    }

    @PostMapping("/{userId}/block")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse blockUser(@PathVariable Long userId,
                                  @AuthenticationPrincipal AuthPrincipal caller) {
        return userService.blockUser(caller, userId);
    }

    @PostMapping("/{userId}/unblock")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse unblockUser(@PathVariable Long userId) {
        return userService.unblockUser(userId);
    }

    @PutMapping("/{userId}/commission")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse setUserCommission(@PathVariable Long userId,
                                          @RequestBody SetCommissionRequest request) {
        return userService.setCommission(userId, request);
    }
}
