package com.urbansync.service;

import com.urbansync.dto.CreateDepartmentRequest;
import com.urbansync.dto.DepartmentDto;
import com.urbansync.entity.Department;
import com.urbansync.entity.GrievanceStatus;
import com.urbansync.entity.Role;
import com.urbansync.entity.User;
import com.urbansync.exception.BadRequestException;
import com.urbansync.exception.ConflictException;
import com.urbansync.exception.ResourceNotFoundException;
import com.urbansync.repository.DepartmentRepository;
import com.urbansync.repository.GrievanceRepository;
import com.urbansync.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DepartmentService {

    private static final String DEFAULT_DEPT_PASSWORD = "dept1234";

    private static final List<GrievanceStatus> ACTIVE_STATUSES = List.of(
            GrievanceStatus.SUBMITTED,
            GrievanceStatus.ACCEPTED,
            GrievanceStatus.IN_PROGRESS
    );

    private final DepartmentRepository departmentRepository;
    private final GrievanceRepository grievanceRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            GrievanceRepository grievanceRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.departmentRepository = departmentRepository;
        this.grievanceRepository = grievanceRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<DepartmentDto> listAll() {
        return departmentRepository.findAll().stream()
                .map(dept -> DepartmentDto.from(dept, countActiveWorkload(dept.getId())))
                .toList();
    }

    public Department getById(String departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + departmentId));
    }

    @Transactional
    public DepartmentDto createDepartment(CreateDepartmentRequest request) {
        String cleanName = request.name().trim();
        String cleanEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String cleanHead = request.head().trim();
        String cleanCategory = (request.category() == null || request.category().isBlank())
                ? cleanName
                : request.category().trim();

        String rawPassword = (request.password() == null || request.password().isBlank())
                ? DEFAULT_DEPT_PASSWORD
                : request.password();
        if (rawPassword.length() < 8) {
            throw new BadRequestException("Department login password must be at least 8 characters long.");
        }

        if (departmentRepository.existsByNameIgnoreCase(cleanName)
                || departmentRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ConflictException("This department or official email is already registered.");
        }
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ConflictException("An account with this Email ID already exists. Please use a unique official department email.");
        }

        Department dept = new Department();
        dept.setId("DEPT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        dept.setCode(toCode(cleanName));
        dept.setName(cleanName);
        dept.setCategory(cleanCategory);
        dept.setHead(cleanHead);
        dept.setEmail(cleanEmail);
        // Only the primary Roads & Pothole Maintenance Division has AI enabled
        dept.setPrimaryRoads(false);
        dept.setAiEnabled(false);

        Department saved = departmentRepository.save(dept);

        // Provision a department login account so the department head can sign in immediately
        User deptUser = new User();
        deptUser.setId("DUSR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        deptUser.setRole(Role.DEPARTMENT);
        deptUser.setName(cleanName);
        deptUser.setEmail(cleanEmail);
        deptUser.setContact("+910000000000");
        deptUser.setAddress(cleanName + " (" + cleanHead + ")");
        deptUser.setDepartmentId(saved.getId());
        deptUser.setPasswordHash(passwordEncoder.encode(rawPassword));
        deptUser.setActive(true);
        userRepository.save(deptUser);

        return DepartmentDto.from(saved, 0L);
    }

    @Transactional
    public void deleteDepartment(String departmentId) {
        Department dept = getById(departmentId);
        if (dept.isPrimaryRoads()) {
            throw new ConflictException("The primary Roads & Pothole Maintenance Division cannot be deleted.");
        }
        long activeTasks = countActiveWorkload(dept.getId());
        if (activeTasks > 0) {
            throw new ConflictException("Cannot delete \"" + dept.getName() + "\" because "
                    + activeTasks + " active/uncompleted complaint(s) are currently assigned to it.");
        }
        userRepository.deleteByDepartmentId(dept.getId());
        departmentRepository.delete(dept);
    }

    private long countActiveWorkload(String departmentId) {
        return grievanceRepository.countByDepartmentIdAndStatusIn(departmentId, ACTIVE_STATUSES);
    }

    private String toCode(String name) {
        String slug = name.toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40);
        }
        if (departmentRepository.findByCodeIgnoreCase(slug).isPresent()) {
            slug = slug + "_" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
        }
        return slug;
    }
}
