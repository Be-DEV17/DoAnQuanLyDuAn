package com.yogastudio.security;

import com.yogastudio.modules.auth.RevokedToken;
import com.yogastudio.modules.auth.RevokedTokenRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

/**
 * Thu hồi JWT khi người dùng đăng xuất (WBS 1.3.2.1).
 */
@Service
public class TokenBlacklistService {

    private final RevokedTokenRepository revokedTokenRepository;

    public TokenBlacklistService(RevokedTokenRepository revokedTokenRepository) {
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Transactional
    public void revoke(String rawToken, LocalDateTime expiresAt) {
        String hash = sha256(rawToken);
        if (!revokedTokenRepository.existsByTokenHash(hash)) {
            RevokedToken rt = new RevokedToken();
            rt.setTokenHash(hash);
            rt.setExpiresAt(expiresAt != null ? expiresAt : LocalDateTime.now().plusDays(1));
            revokedTokenRepository.save(rt);
        }
    }

    public boolean isRevoked(String rawToken) {
        return revokedTokenRepository.existsByTokenHash(sha256(rawToken));
    }

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void cleanupExpired() {
        revokedTokenRepository.deleteByExpiresAtBefore(LocalDateTime.now());
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}
