package com.medivista.ehis.presentation.api;

import com.medivista.ehis.application.clinical.ClinicalImportService;
import com.medivista.ehis.application.clinical.ClinicalImportService.ImportResult;
import com.medivista.ehis.common.binary.BinaryParseException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST API for clinical binary package import — used by web UI and HL7 bridges.
 */
@RestController
@RequestMapping("/api/v1/clinical")
public class ClinicalImportController {

    private final ClinicalImportService importService;

    public ClinicalImportController(ClinicalImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/import")
    public ResponseEntity<ImportResult> importFile(@RequestParam String format,
                                                   @RequestParam MultipartFile file) throws Exception {
        byte[] bytes = file.getBytes();
        try {
            return ResponseEntity.ok(importService.importPackage(format, bytes));
        } catch (BinaryParseException ex) {
            return ResponseEntity.badRequest().build();
        }
    }

}
