package com.medivista.ehis.presentation.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Primary MVC controller for EHIS HTML dashboard and module navigation.
 */
@Controller
public class DashboardController {

    private static final String[] MODULES = {
            "Patient Registration", "EMR", "Laboratory", "Radiology", "Pharmacy",
            "Billing", "Insurance Claims", "ICU Monitoring", "Scheduling",
            "Doctors", "Nurse Dashboard", "Emergency", "Blood Bank", "Inventory",
            "Device Integration", "Audit Logs", "Notifications"
    };

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("modules", MODULES);
        model.addAttribute("productName", "Medivista EHIS");
        model.addAttribute("version", "4.2.1");
        return "dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/clinical/import")
    public String importPackages(Model model) {
        model.addAttribute("formats", new String[]{
                "Medical Archive Package (.map)", "Imaging Metadata",
                "Laboratory Result Package", "Device Telemetry Stream",
                "Patient Timeline Package", "Clinical Notes",
                "Binary Prescription Package", "Insurance Claim Package",
                "Medical Resource Manifest", "Database Snapshot",
                "HL7 v2 Binary Envelope", "DICOMDIR Index",
                "Medication Administration Record", "Surgical Case Log",
                "FHIR Bundle Binary", "Audit Trail Export",
                "Compressed Archive Chain", "Cross-Reference Graph"
        });
        return "clinical/import";
    }

}
