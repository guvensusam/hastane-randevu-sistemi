package com.hospital.service;

import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AuthDtos;
import com.hospital.exception.BusinessException;
import com.hospital.exception.UnauthorizedException;
import com.hospital.pattern.factory.PasswordHasher;
import com.hospital.pattern.factory.UserCreationParams;
import com.hospital.pattern.factory.UserFactory;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.UserRepository;
import com.hospital.security.SessionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final UserFactory userFactory;
    private final SessionManager sessionManager;

    public AuthService(
            UserRepository userRepository,
            PatientRepository patientRepository,
            UserFactory userFactory,
            SessionManager sessionManager
    ) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.userFactory = userFactory;
        this.sessionManager = sessionManager;
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        if (request == null || request.usernameOrEmail() == null || request.usernameOrEmail().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new BusinessException("Kullanıcı adı/e-posta ve şifre alanları zorunludur.");
        }

        String identifier = request.usernameOrEmail().trim();
        User user = userRepository.findByUsernameIgnoreCase(identifier)
                .or(() -> userRepository.findByEmailIgnoreCase(identifier))
                .orElseThrow(() -> new UnauthorizedException("Kullanıcı adı/e-posta veya şifre hatalı."));

        if (!user.isActive()) {
            throw new UnauthorizedException("Hesabınız pasif durumdadır. Hastane personeli ile iletişime geçiniz.");
        }

        if (!PasswordHasher.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Kullanıcı adı/e-posta veya şifre hatalı.");
        }

        String token = sessionManager.createSession(user);
        return new AuthDtos.AuthResponse(token, DtoMapper.toUserProfile(user));
    }

    @Transactional
    public AuthDtos.AuthResponse registerPatient(AuthDtos.PatientRegisterRequest request) {
        if (request == null) {
            throw new BusinessException("Kayıt bilgileri boş olamaz.");
        }
        validateUniqueUserFields(request.username(), request.email(), request.tcNo());

        UserCreationParams params = new UserCreationParams();
        params.setRole(Role.PATIENT);
        params.setUsername(request.username());
        params.setRawPassword(request.password());
        params.setFirstName(request.firstName());
        params.setLastName(request.lastName());
        params.setEmail(request.email());
        params.setPhone(request.phone());
        params.setTcNo(request.tcNo());
        params.setBirthDate(request.birthDate());
        params.setBloodType(request.bloodType());
        params.setAddress(request.address());

        // Factory Method deseni ile polimorfik Patient nesnesi oluşturulur
        Patient patient = (Patient) userFactory.createUser(params);
        Patient saved = patientRepository.save(patient);

        String token = sessionManager.createSession(saved);
        return new AuthDtos.AuthResponse(token, DtoMapper.toUserProfile(saved));
    }

    @Transactional
    public AuthDtos.UserProfileResponse updateOwnProfile(User user, AuthDtos.ProfileUpdateRequest request) {
        if (request == null) {
            throw new BusinessException("Güncelleme bilgisi boş olamaz.");
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().equalsIgnoreCase(user.getEmail())
                && userRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new BusinessException("Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }
        if (request.firstName() != null && !request.firstName().isBlank()) {
            user.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null && !request.lastName().isBlank()) {
            user.setLastName(request.lastName().trim());
        }
        user.updateContactInfo(request.email(), request.phone());

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.newPassword().length() < 4) {
                throw new BusinessException("Yeni şifre en az 4 karakter olmalıdır.");
            }
            user.setPasswordHash(PasswordHasher.hash(request.newPassword()));
        }

        if (user instanceof Patient patient) {
            if (request.address() != null) {
                patient.setAddress(request.address().trim());
            }
            if (request.bloodType() != null && !request.bloodType().isBlank()) {
                patient.setBloodType(request.bloodType().trim());
            }
            if (request.birthDate() != null) {
                patient.setBirthDate(request.birthDate());
            }
        }

        User saved = userRepository.save(user);
        return DtoMapper.toUserProfile(saved);
    }

    public void logout(String token) {
        sessionManager.invalidateSession(token);
    }

    private void validateUniqueUserFields(String username, String email, String tcNo) {
        if (username != null && userRepository.existsByUsernameIgnoreCase(username.trim())) {
            throw new BusinessException("Bu kullanıcı adı zaten kayıtlıdır.");
        }
        if (email != null && userRepository.existsByEmailIgnoreCase(email.trim())) {
            throw new BusinessException("Bu e-posta adresi zaten kayıtlıdır.");
        }
        if (tcNo != null && patientRepository.existsByTcNo(tcNo.trim())) {
            throw new BusinessException("Bu T.C. Kimlik Numarası ile kayıtlı bir hasta zaten mevcuttur.");
        }
    }
}
