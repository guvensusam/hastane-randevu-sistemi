package com.hospital.security;

import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.exception.ForbiddenException;
import com.hospital.exception.UnauthorizedException;
import com.hospital.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rol Bazlı Yetkilendirme (RBAC) ve Oturum Yöneticisi.
 * Her HTTP isteğinde X-Auth-Token başlığı doğrulanır ve kullanıcının rol yetkisi kontrol edilir.
 */
@Component
public class SessionManager {

    public record SessionData(Long userId, String username, Role role, LocalDateTime createdAt) {}

    private final Map<String, SessionData> sessions = new ConcurrentHashMap<>();
    private final UserRepository userRepository;

    public SessionManager(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String createSession(User user) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, new SessionData(user.getId(), user.getUsername(), user.getRole(), LocalDateTime.now()));
        return token;
    }

    public void invalidateSession(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    public User requireAuthenticated(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Oturum bulunamadı. Lütfen sisteme giriş yapınız.");
        }
        SessionData data = sessions.get(token.trim());
        if (data == null) {
            throw new UnauthorizedException("Oturumunuz geçersiz veya süresi dolmuş. Lütfen tekrar giriş yapınız.");
        }
        User user = userRepository.findById(data.userId())
                .orElseThrow(() -> new UnauthorizedException("Kullanıcı kaydı bulunamadı."));
        if (!user.isActive()) {
            sessions.remove(token.trim());
            throw new ForbiddenException("Hesabınız pasif durumdadır. Hastane personeli ile iletişime geçiniz.");
        }
        return user;
    }

    public User requireRoles(String token, Role... allowedRoles) {
        User user = requireAuthenticated(token);
        boolean permitted = Arrays.stream(allowedRoles).anyMatch(r -> r == user.getRole());
        if (!permitted) {
            throw new ForbiddenException("Bu işlem için yetkiniz bulunmamaktadır. (Rolünüz: "
                    + user.getRoleDisplayName() + ")");
        }
        return user;
    }
}
