package com.urbansync.config;

import com.urbansync.entity.*;
import com.urbansync.repository.ContractorRepository;
import com.urbansync.repository.DepartmentRepository;
import com.urbansync.repository.GrievanceRepository;
import com.urbansync.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final ContractorRepository contractorRepository;
    private final GrievanceRepository grievanceRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            ContractorRepository contractorRepository,
            GrievanceRepository grievanceRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.contractorRepository = contractorRepository;
        this.grievanceRepository = grievanceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedDepartments();
        seedUsers();
        seedContractors();
        seedGrievances();
    }

    private void seedDepartments() {
        if (departmentRepository.count() > 0) {
            return;
        }
        Department roads = new Department();
        roads.setId("DEPT-101");
        roads.setCode("POTHOLE_ROADS");
        roads.setName("Roads & Pothole Maintenance Division");
        roads.setCategory("Road Potholes & Surface Restoration");
        roads.setHead("Ravi Kumar");
        roads.setEmail("roads.dept@urbansync.com");
        roads.setPrimaryRoads(true);
        roads.setAiEnabled(true);

        Department lighting = new Department();
        lighting.setId("DEPT-102");
        lighting.setCode("STREET_LIGHTING");
        lighting.setName("Street Lighting & Electrical Division");
        lighting.setCategory("Broken Streetlights & Dark Zones");
        lighting.setHead("Amit Verma");
        lighting.setEmail("lighting.dept@urbansync.com");
        lighting.setPrimaryRoads(false);
        lighting.setAiEnabled(false);

        Department sanitation = new Department();
        sanitation.setId("DEPT-103");
        sanitation.setCode("SANITATION_WASTE");
        sanitation.setName("Sanitation & Waste Management Division");
        sanitation.setCategory("Garbage Collection & Drainage Cleaning");
        sanitation.setHead("Neha Das");
        sanitation.setEmail("sanitation.dept@urbansync.com");
        sanitation.setPrimaryRoads(false);
        sanitation.setAiEnabled(false);

        departmentRepository.save(roads);
        departmentRepository.save(lighting);
        departmentRepository.save(sanitation);
    }

    private void seedUsers() {
        if (userRepository.count() > 0) {
            return;
        }
        User citizen1 = new User();
        citizen1.setId("USR-101");
        citizen1.setRole(Role.USER);
        citizen1.setName("Aarav Sharma");
        citizen1.setEmail("citizen@urbansync.com");
        citizen1.setContact("+919876543210");
        citizen1.setAddress("Plot 42, Saheed Nagar, Bhubaneswar");
        citizen1.setPasswordHash(passwordEncoder.encode("user1234"));
        citizen1.setActive(true);

        User citizen2 = new User();
        citizen2.setId("USR-102");
        citizen2.setRole(Role.USER);
        citizen2.setName("Priya Mohanty");
        citizen2.setEmail("priya@urbansync.com");
        citizen2.setContact("+919123456780");
        citizen2.setAddress("Patia Station Road, Bhubaneswar");
        citizen2.setPasswordHash(passwordEncoder.encode("user1234"));
        citizen2.setActive(true);

        User deptUser = new User();
        deptUser.setId("DEPT-201");
        deptUser.setRole(Role.DEPARTMENT);
        deptUser.setName("Roads & Pothole Maintenance Division");
        deptUser.setEmail("roads.dept@urbansync.com");
        deptUser.setContact("+916742531100");
        deptUser.setAddress("BMC Engineering Wing, Unit-4, Bhubaneswar");
        deptUser.setDepartmentId("DEPT-101");
        deptUser.setPasswordHash(passwordEncoder.encode("dept1234"));
        deptUser.setActive(true);

        User lightingDeptUser = new User();
        lightingDeptUser.setId("DEPT-202");
        lightingDeptUser.setRole(Role.DEPARTMENT);
        lightingDeptUser.setName("Street Lighting & Electrical Division");
        lightingDeptUser.setEmail("lighting.dept@urbansync.com");
        lightingDeptUser.setContact("+916742531102");
        lightingDeptUser.setAddress("Street Lighting Wing, Bhubaneswar");
        lightingDeptUser.setDepartmentId("DEPT-102");
        lightingDeptUser.setPasswordHash(passwordEncoder.encode("dept1234"));
        lightingDeptUser.setActive(true);

        User sanitationDeptUser = new User();
        sanitationDeptUser.setId("DEPT-203");
        sanitationDeptUser.setRole(Role.DEPARTMENT);
        sanitationDeptUser.setName("Sanitation & Waste Management Division");
        sanitationDeptUser.setEmail("sanitation.dept@urbansync.com");
        sanitationDeptUser.setContact("+916742531103");
        sanitationDeptUser.setAddress("Sanitation Wing, Bhubaneswar");
        sanitationDeptUser.setDepartmentId("DEPT-103");
        sanitationDeptUser.setPasswordHash(passwordEncoder.encode("dept1234"));
        sanitationDeptUser.setActive(true);

        User adminUser = new User();
        adminUser.setId("ADM-001");
        adminUser.setRole(Role.ADMIN);
        adminUser.setName("System Administrator");
        adminUser.setEmail("admin@urbansync.com");
        adminUser.setContact("+916742530001");
        adminUser.setAddress("UrbanSync Central Control Cell, Bhubaneswar");
        adminUser.setPasswordHash(passwordEncoder.encode("admin1234"));
        adminUser.setActive(true);

        userRepository.save(citizen1);
        userRepository.save(citizen2);
        userRepository.save(deptUser);
        userRepository.save(lightingDeptUser);
        userRepository.save(sanitationDeptUser);
        userRepository.save(adminUser);
    }

    private void seedContractors() {
        if (contractorRepository.count() > 0) {
            return;
        }
        Contractor c1 = new Contractor();
        c1.setId("CON-101");
        c1.setName("Kalinga Roadways & Infra Pvt. Ltd.");
        c1.setEmail("operations@kalingaroadways.com");
        c1.setContact("+919437011223");

        Contractor c2 = new Contractor();
        c2.setId("CON-102");
        c2.setName("Utkal Civil & Asphalt Works");
        c2.setEmail("projects@utkalasphalt.com");
        c2.setContact("+919861099887");

        Contractor c3 = new Contractor();
        c3.setId("CON-103");
        c3.setName("Bhubaneswar Metro Paving Co.");
        c3.setEmail("support@bbsrpaving.com");
        c3.setContact("+919437088990");

        contractorRepository.save(c1);
        contractorRepository.save(c2);
        contractorRepository.save(c3);
    }

    private void seedGrievances() {
        if (grievanceRepository.count() > 0) {
            return;
        }
        Grievance g1 = new Grievance();
        g1.setId("URB-2026-1001");
        g1.setCitizenId("USR-101");
        g1.setCitizenName("Aarav Sharma");
        g1.setCitizenContact("+919876543210");
        g1.setDepartmentId("DEPT-101");
        g1.setDepartmentName("Roads & Pothole Maintenance Division");
        g1.setCategory("Road Potholes");
        g1.setLocation("Janpath Road, Near Ram Mandir Square, Ward 34");
        g1.setLandmark("Opposite Reliance Trends");
        g1.setCoordinates("20.28150, 85.84210");
        g1.setDescription("Deep twin potholes in the middle lane causing heavy traffic slowdown and two-wheeler skids.");
        g1.setBeforePhoto("https://images.unsplash.com/photo-1515162816999-a0c47dc192f7?auto=format&fit=crop&w=800&q=80");
        g1.setStatus(GrievanceStatus.IN_PROGRESS);
        g1.setContractorId("CON-101");
        g1.setContractorName("Kalinga Roadways & Infra Pvt. Ltd.");
        g1.setContractorEmail("operations@kalingaroadways.com");
        g1.setContractorContact("+919437011223");
        g1.setDeptRemarks("Site inspected. Bitumen patching crew assigned.");
        g1.setSubmittedDate("2026-12-05");
        g1.setUpdatedDate("2026-12-07");
        g1.setAiEvaluated(false);
        g1.setAiStatus(AiStatus.NO_IMAGE);
        g1.setAiMessage("Seeded sample grievance.");
        g1.addTimelineEntry("Complaint Lodged", "Pothole grievance registered by citizen.", "05 Dec 2026, 10:00 AM");
        g1.addTimelineEntry("Contractor Mobilized", "Assigned Kalinga Roadways & Infra Pvt. Ltd.", "06 Dec 2026, 11:30 AM");
        g1.addTimelineEntry("Restoration Underway", "Site inspected. Bitumen patching crew assigned.", "07 Dec 2026, 02:15 PM");

        Grievance g2 = new Grievance();
        g2.setId("URB-2026-1002");
        g2.setCitizenId("USR-101");
        g2.setCitizenName("Aarav Sharma");
        g2.setCitizenContact("+919876543210");
        g2.setDepartmentId("DEPT-101");
        g2.setDepartmentName("Roads & Pothole Maintenance Division");
        g2.setCategory("Waterlogged Pits");
        g2.setLocation("Jaydev Vihar Main Stretch, Ward 26");
        g2.setLandmark("Near Biju Patnaik College Gate");
        g2.setCoordinates("20.29980, 85.82240");
        g2.setDescription("Wide waterlogged crater on the left service lane hidden during evening hours.");
        g2.setBeforePhoto("https://images.unsplash.com/photo-1541888946425-d81bb19240f5?auto=format&fit=crop&w=800&q=80");
        g2.setStatus(GrievanceStatus.RESOLVED);
        g2.setContractorId("CON-102");
        g2.setContractorName("Utkal Civil & Asphalt Works");
        g2.setContractorEmail("projects@utkalasphalt.com");
        g2.setContractorContact("+919861099887");
        g2.setDeptRemarks("Pothole filled, leveled, and compacted. Verified on-site.");
        g2.setResolutionPhoto("https://images.unsplash.com/photo-1449824913935-59a10b8d2000?auto=format&fit=crop&w=800&q=80");
        g2.setSubmittedDate("2026-11-28");
        g2.setUpdatedDate("2026-12-03");
        g2.setAiEvaluated(false);
        g2.setAiStatus(AiStatus.NO_IMAGE);
        g2.setAiMessage("Seeded sample grievance.");
        g2.addTimelineEntry("Complaint Lodged", "Pothole grievance registered by citizen.", "28 Nov 2026, 09:30 AM");
        g2.addTimelineEntry("Surface Restored", "Pothole filled, leveled, and compacted. Verified on-site.", "03 Dec 2026, 04:45 PM");

        Grievance g3 = new Grievance();
        g3.setId("URB-2026-1003");
        g3.setCitizenId("USR-102");
        g3.setCitizenName("Priya Mohanty");
        g3.setCitizenContact("+919123456780");
        g3.setDepartmentId("DEPT-101");
        g3.setDepartmentName("Roads & Pothole Maintenance Division");
        g3.setCategory("Damaged Asphalt");
        g3.setLocation("Patia Station Road, Ward 03");
        g3.setLandmark("200m before KIIT Square");
        g3.setCoordinates("20.35330, 85.82660");
        g3.setDescription("Crumbled road edge and multiple shallow potholes across a 15-meter stretch.");
        g3.setBeforePhoto("https://images.unsplash.com/photo-1515162816999-a0c47dc192f7?auto=format&fit=crop&w=800&q=80");
        g3.setStatus(GrievanceStatus.SUBMITTED);
        g3.setDeptRemarks("Awaiting review by Roads & Pothole Maintenance Division.");
        g3.setSubmittedDate("2026-12-09");
        g3.setUpdatedDate("2026-12-09");
        g3.setAiEvaluated(false);
        g3.setAiStatus(AiStatus.NO_IMAGE);
        g3.setAiMessage("Seeded sample grievance.");
        g3.addTimelineEntry("Complaint Lodged", "Pothole grievance registered by citizen.", "09 Dec 2026, 11:15 AM");

        grievanceRepository.save(g1);
        grievanceRepository.save(g2);
        grievanceRepository.save(g3);
    }
}
