package com.hospital.service;

import com.hospital.domain.entity.Department;
import com.hospital.dto.ManagementDtos;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public List<ManagementDtos.DepartmentResponse> listDepartments(boolean onlyActive) {
        List<Department> list = onlyActive
                ? departmentRepository.findByActiveTrueOrderByNameAsc()
                : departmentRepository.findAllByOrderByNameAsc();
        return list.stream().map(DtoMapper::toDepartment).toList();
    }

    @Transactional
    public ManagementDtos.DepartmentResponse createDepartment(ManagementDtos.DepartmentRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new BusinessException("Branş adı zorunludur.");
        }
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException("'" + name + "' adlı branş zaten mevcut.");
        }
        int slotMinutes = (request.defaultSlotMinutes() != null && request.defaultSlotMinutes() >= 10)
                ? request.defaultSlotMinutes() : 30;

        Department dept = new Department();
        dept.setName(name);
        dept.setDescription(request.description() != null ? request.description().trim() : "");
        dept.setDefaultSlotMinutes(slotMinutes);
        dept.setActive(request.active() == null || request.active());
        return DtoMapper.toDepartment(departmentRepository.save(dept));
    }

    @Transactional
    public ManagementDtos.DepartmentResponse updateDepartment(Long id, ManagementDtos.DepartmentRequest request) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branş bulunamadı: " + id));
        if (request.name() != null && !request.name().isBlank()) {
            String newName = request.name().trim();
            if (!newName.equalsIgnoreCase(dept.getName()) && departmentRepository.existsByNameIgnoreCase(newName)) {
                throw new BusinessException("'" + newName + "' adlı başka bir branş zaten mevcut.");
            }
            dept.setName(newName);
        }
        if (request.description() != null) {
            dept.setDescription(request.description().trim());
        }
        if (request.defaultSlotMinutes() != null && request.defaultSlotMinutes() >= 10) {
            dept.setDefaultSlotMinutes(request.defaultSlotMinutes());
        }
        if (request.active() != null) {
            dept.setActive(request.active());
        }
        return DtoMapper.toDepartment(departmentRepository.save(dept));
    }

    @Transactional
    public void deleteDepartment(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branş bulunamadı: " + id));
        // Mevcut doktor/randevu bütünlüğünü korumak için pasif duruma alınır
        dept.setActive(false);
        departmentRepository.save(dept);
    }
}
