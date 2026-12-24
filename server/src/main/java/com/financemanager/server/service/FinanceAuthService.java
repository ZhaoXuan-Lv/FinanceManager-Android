package com.financemanager.server.service;

import com.financemanager.server.common.BusinessException;
import com.financemanager.server.dto.FinanceAuthRequest;
import com.financemanager.server.dto.FinanceAuthResponse;
import com.financemanager.server.entity.FinanceUser;
import com.financemanager.server.mapper.FinanceAuthMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

@Service
public class FinanceAuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String TOKEN_PREFIX = "Bearer ";

    private final FinanceAuthMapper authMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public FinanceAuthService(FinanceAuthMapper authMapper) {
        this.authMapper = authMapper;
    }

    @Transactional
    public FinanceAuthResponse register(FinanceAuthRequest request) {
        String username = request.username().trim();
        if (authMapper.countByUsername(username) > 0) {
            throw new BusinessException(409, "用户名已存在");
        }
        FinanceUser user = new FinanceUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        authMapper.insert(user);
        authMapper.deleteExpiredSessions();
        return new FinanceAuthResponse(user.getId(), user.getUsername(), createToken(user.getId()));
    }

    public FinanceAuthResponse login(FinanceAuthRequest request) {
        FinanceUser user = authMapper.findByUsername(request.username().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        authMapper.deleteExpiredSessions();
        return new FinanceAuthResponse(user.getId(), user.getUsername(), createToken(user.getId()));
    }

    public FinanceUser requireUser(String authorization) {
        String token = extractToken(authorization);
        Long userId = authMapper.findUserIdByTokenHash(hashToken(token));
        if (userId == null) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        FinanceUser user = authMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return user;
    }

    public void logout(String authorization) {
        if (authorization == null || !authorization.startsWith(TOKEN_PREFIX)) {
            return;
        }
        String token = authorization.substring(TOKEN_PREFIX.length()).trim();
        if (!token.isEmpty()) {
            authMapper.deleteSession(hashToken(token));
        }
    }

    private String createToken(Long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        authMapper.insertSession(hashToken(token), userId);
        return token;
    }

    private String extractToken(String authorization) {
        if (authorization == null || !authorization.startsWith(TOKEN_PREFIX)) {
            throw new BusinessException(401, "请先登录");
        }
        String token = authorization.substring(TOKEN_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw new BusinessException(401, "请先登录");
        }
        return token;
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
