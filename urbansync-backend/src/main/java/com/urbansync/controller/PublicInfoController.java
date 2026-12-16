package com.urbansync.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PublicInfoController {

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "urbansync-backend",
                "timestamp", Instant.now().toString()
        ));
    }

    @GetMapping("/public/officers")
    public ResponseEntity<Map<String, Object>> officers() {
        Map<String, String> nodalOfficer = Map.of(
                "initials", "AK",
                "name", "Aman Kumar",
                "designation", "Chief Nodal Officer & Central Portal Administrator",
                "division", "Central, North, South, East & West Zones (All Zones)",
                "email", "aman.kumar@urbansync.com",
                "officeHours", "Mon – Sat, 10:00 AM – 6:00 PM"
        );
        List<Map<String, String>> departmentOfficials = List.of(
                Map.of(
                        "initials", "RK",
                        "name", "Ravi Kumar",
                        "designation", "Executive Engineer — Roads & Pothole Maintenance",
                        "division", "Central & North Zone",
                        "email", "ravi.kumar@urbansync.com",
                        "officeHours", "Mon – Sat, 10:00 AM – 5:30 PM"
                ),
                Map.of(
                        "initials", "KS",
                        "name", "Kiran Sharma",
                        "designation", "Assistant Executive Engineer — Asphalt & Surface Works",
                        "division", "South & East Zone",
                        "email", "kiran.sharma@urbansync.com",
                        "officeHours", "Mon – Sat, 10:00 AM – 5:30 PM"
                ),
                Map.of(
                        "initials", "PV",
                        "name", "Pooja Verma",
                        "designation", "Assistant Engineer — Field Inspection & Restoration",
                        "division", "West Zone & Arterial Roads",
                        "email", "pooja.verma@urbansync.com",
                        "officeHours", "Mon – Sat, 10:00 AM – 5:00 PM"
                )
        );
        return ResponseEntity.ok(Map.of(
                "centralNodalOfficer", nodalOfficer,
                "departmentOfficials", departmentOfficials
        ));
    }

    @GetMapping("/public/faqs")
    public ResponseEntity<List<Map<String, String>>> faqs() {
        return ResponseEntity.ok(List.of(
                Map.of(
                        "q", "What types of civic issues can be reported on UrbanSync?",
                        "a", "Currently UrbanSync handles road pothole detection and surface damage grievances—including road potholes, surface cave-ins, waterlogged pits, and damaged asphalt."
                ),
                Map.of(
                        "q", "Do I need to register before lodging a pothole complaint?",
                        "a", "Yes. Citizens must register with their name, mobile number, address, and a valid email address before submitting a pothole complaint."
                ),
                Map.of(
                        "q", "Which image file formats are allowed for pothole photographs?",
                        "a", "Only JPG, JPEG, PNG, and GIF image files are allowed for pothole photos and completion proof uploads."
                ),
                Map.of(
                        "q", "How are complaints tracked and marked resolved?",
                        "a", "Accepted complaints move through 4 phases with timestamps and department feedback—(1) Complaint Lodged, (2) Contractor Mobilized, (3) Restoration Underway, and (4) Surface Restored."
                )
        ));
    }
}
