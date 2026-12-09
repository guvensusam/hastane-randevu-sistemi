package com.hospital.service;

import com.hospital.domain.entity.Patient;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AuthDtos;
import com.hospital.dto.ManagementDtos;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.pattern.factory.UserCreationParams;
import com.hospital.pattern.factory.UserFactory;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final UserFactory userFactory;

    public PatientService(
            PatientRepository patientRepository,
            UserRepository userRepository,
            UserFactory userFactory
    ) {
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.userFactory = userFactory;
    }

    public List<ManagementDtos.PatientSummaryResponse> searchPatients(String query) {
        return patientRepository.searchPatients(query)
                .stream()
                .map(DtoMapper::toPatientSummary)
                .toList();
    }

    @Transactional
    public ManagementDtos.PatientSummaryResponse createPatientByStaff(AuthDtos.PatientRegisterRequest request) {
        if (request == null) {
            throw new BusinessException("Hasta kayıt bilgileri boş olamaz.");
        }
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new BusinessException("Bu kullanıcı adı zaten kayıtlıdır.");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Bu e-posta adresi zaten kayıtlıdır.");
        }
        if (patientRepository.existsByTcNo(request.tcNo())) {
            throw new BusinessException("Bu T.C. Kimlik Numarası zaten kayıtlıdır.");
        }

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

        Patient patient = (Patient) userFactory.createUser(params);
        return DtoMapper.toPatientSummary(patientRepository.save(patient));
    }

    @Transactional
    public ManagementDtos.PatientSummaryResponse updatePatientByStaff(
            Long patientId,
            ManagementDtos.UpdatePatientByStaffRequest request
    ) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Hasta kaydı bulunamadı: " + patientId));

        if (request.firstName() != null && !request.firstName().isBlank()) {
            patient.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null && !request.lastName().isBlank()) {
            patient.setLastName(request.lastName().trim());
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().equalsIgnoreCase(patient.getEmail())
                && userRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new BusinessException("Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }
        patient.updateContactInfo(request.email(), request.phone());
        if (request.birthDate() != null) {
            patient.setBirthDate(request.birthDate());
        }
        if (request.bloodType() != null) {
            patient.setBloodType(request.bloodType().trim());
        }
        if (request.address() != null) {
            patient.setAddress(request.address().trim());
        }
        if (request.active() != null) {
            patient.setActive(request.active());
        }
        return DtoMapper.toPatientSummary(patientRepository.save(patient));
    }

    @Transactional
    public void deactivatePatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Hasta kaydı bulunamadı: " + patientId));
        patient.setActive(false);
        patientRepository.save(patient);
    }
}
