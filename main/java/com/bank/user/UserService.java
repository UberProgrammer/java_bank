package com.bank.user;

import com.bank.bill.Bill;
import com.bank.bill.BillRepository;
import com.bank.common.ApiException;
import com.bank.security.AuthPrincipal;
import com.bank.security.JwtService;
import com.bank.settings.SettingsService;
import com.bank.user.dto.AssignRoleRequest;
import com.bank.user.dto.BillResponse;
import com.bank.user.dto.CreateUserRequest;
import com.bank.user.dto.LoginRequest;
import com.bank.user.dto.SetCommissionRequest;
import com.bank.user.dto.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class UserService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_LOGIN_LENGTH = 50;

    private final UserRepository userRepository;
    private final BillRepository billRepository;
    private final SettingsService settingsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository userRepository,
                       BillRepository billRepository,
                       SettingsService settingsService,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.billRepository = billRepository;
        this.settingsService = settingsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public String login(LoginRequest request) {
        if (request == null || isBlank(request.login()) || isBlank(request.password())) {
            throw ApiException.badRequest("Логин и пароль обязательны");
        }
        User user = userRepository.findByLogin(request.login().trim())
                .orElseThrow(() -> ApiException.unauthorized("Неверный логин или пароль"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Неверный логин или пароль");
        }
        if (user.isBlocked()) {
            throw ApiException.forbidden("Пользователь заблокирован");
        }
        return jwtService.generateToken(user);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request, AuthPrincipal caller) {
        if (request == null) {
            throw ApiException.badRequest("Некорректные данные запроса");
        }
        String login = request.login() == null ? "" : request.login().trim();
        if (login.isEmpty()) {
            throw ApiException.badRequest("Логин не может быть пустым");
        }
        if (login.length() > MAX_LOGIN_LENGTH) {
            throw ApiException.badRequest("Логин не может быть длиннее 50 символов");
        }
        if (userRepository.existsByLogin(login)) {
            throw ApiException.conflict("Пользователь с таким логином уже существует");
        }
        if (request.password() == null || request.password().length() < MIN_PASSWORD_LENGTH) {
            throw ApiException.badRequest("Пароль должен быть не короче 6 символов");
        }

        Role role = request.role() == null ? Role.USER : request.role();
        if (request.role() != null && (caller == null || caller.role() != Role.ADMIN)) {
            throw ApiException.forbidden("Недостаточно прав");
        }

        User user = new User(login, passwordEncoder.encode(request.password()), role);
        user.addBill(new Bill(user, settingsService.getDefaultBalance()));
        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse assignRole(AuthPrincipal caller, Long userId, AssignRoleRequest request) {
        requireValidId(userId);
        User user = findUser(userId);
        Role newRole = request == null ? null : request.role();
        if (newRole == null) {
            throw ApiException.badRequest("Недопустимая роль");
        }
        if (user.getId().equals(caller.id())) {
            throw ApiException.badRequest("Нельзя изменить роль самому себе");
        }
        user.setRole(newRole);
        return toResponse(user);
    }

    @Transactional
    public UserResponse blockUser(AuthPrincipal caller, Long userId) {
        requireValidId(userId);
        User user = findUser(userId);
        if (user.isBlocked()) {
            throw ApiException.conflict("Пользователь уже заблокирован");
        }
        if (user.getId().equals(caller.id())) {
            throw ApiException.badRequest("Нельзя заблокировать самого себя");
        }
        user.setBlocked(true);
        return toResponse(user);
    }

    @Transactional
    public UserResponse unblockUser(Long userId) {
        requireValidId(userId);
        User user = findUser(userId);
        if (!user.isBlocked()) {
            throw ApiException.conflict("Пользователь не заблокирован");
        }
        user.setBlocked(false);
        return toResponse(user);
    }

    @Transactional
    public UserResponse setCommission(Long userId, SetCommissionRequest request) {
        requireValidId(userId);
        User user = findUser(userId);
        if (request == null || !request.isCommissionPercentPresent()) {
            throw ApiException.badRequest("Некорректные данные запроса");
        }
        BigDecimal percent = request.getCommissionPercent();
        if (percent != null && (percent.compareTo(BigDecimal.ZERO) < 0 || percent.compareTo(HUNDRED) > 0)) {
            throw ApiException.badRequest("Комиссия должна быть от 0 до 100");
        }
        user.setCommissionPercent(percent);
        return toResponse(user);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("Пользователь не найден"));
    }

    private void requireValidId(Long userId) {
        if (userId == null || userId < 1) {
            throw ApiException.badRequest("Некорректный ID пользователя");
        }
    }

    private UserResponse toResponse(User user) {
        List<BillResponse> bills = user.getBills().stream()
                .sorted(Comparator.comparing(Bill::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(bill -> new BillResponse(bill.getId(), user.getId(), bill.getMoneyAmount()))
                .toList();
        return new UserResponse(
                user.getId(),
                user.getLogin(),
                user.getRole(),
                user.isBlocked(),
                user.getCommissionPercent(),
                bills
        );
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
