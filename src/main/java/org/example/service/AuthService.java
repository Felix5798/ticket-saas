package org.example.service;

import org.example.dto.LoginRequest;
import org.example.dto.LoginResponse;
import org.example.entity.UserEntity;
import org.example.repository.UserRepository;
import org.example.security.TokenStore;
import org.example.security.UserContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final TokenStore tokenStore;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository userRepository, TokenStore tokenStore) {
        this.userRepository = userRepository;
        this.tokenStore = tokenStore;
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null || !StringUtils.hasText(request.getEmail()) || !StringUtils.hasText(request.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "邮箱和密码不能为空");
        }
        UserEntity user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误"));
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号已停用");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误");
        }

        UserContext.LoginUser loginUser = toLoginUser(user);
        String token = tokenStore.create(loginUser);

        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUserId(user.getUserId());
        response.setEmail(user.getEmail());
        response.setTenantId(user.getTenantId());
        response.setTenantName(user.getTenantName());
        response.setAccountType(user.getAccountType());
        response.setDisplayName(user.getDisplayName());
        return response;
    }

    public void logout(String token) {
        tokenStore.remove(token);
    }

    public LoginResponse currentUser() {
        UserContext.LoginUser user = UserContext.getCurrentUser();
        LoginResponse response = new LoginResponse();
        response.setUserId(user.getUserId());
        response.setEmail(user.getEmail());
        response.setTenantId(user.getTenantId());
        response.setTenantName(user.getTenantName());
        response.setAccountType(user.getAccountType());
        response.setDisplayName(user.getDisplayName());
        return response;
    }

    public String encodePassword(String raw) {
        return passwordEncoder.encode(raw);
    }

    private UserContext.LoginUser toLoginUser(UserEntity user) {
        UserContext.LoginUser loginUser = new UserContext.LoginUser();
        loginUser.setUserId(user.getUserId());
        loginUser.setEmail(user.getEmail());
        loginUser.setTenantId(user.getTenantId());
        loginUser.setTenantName(user.getTenantName());
        loginUser.setAccountType(user.getAccountType());
        loginUser.setDisplayName(user.getDisplayName());
        return loginUser;
    }
}
