package com.projectflow.projectflow.importexport.controller;

import com.projectflow.projectflow.common.response.ApiResponse;
import com.projectflow.projectflow.importexport.dto.ImportResult;
import com.projectflow.projectflow.importexport.dto.ProjectFile;
import com.projectflow.projectflow.importexport.service.DataException;
import com.projectflow.projectflow.importexport.service.ExportService;
import com.projectflow.projectflow.importexport.service.ImportService;
import com.projectflow.projectflow.importexport.service.Rules;
import java.io.IOException;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/projects")
public class ImportExportController {
    private final ImportService importService;
    private final ExportService exportService;

    public ImportExportController(ImportService importService, ExportService exportService) {
        this.importService = importService;
        this.exportService = exportService;
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ImportResult>> importProject(
            @RequestParam("file") MultipartFile file, Principal principal) throws IOException {
        if (file.getSize() > Rules.MAX_FILE_BYTES) throw new DataException(413, "The file is larger than 2 MB");
        ImportResult result = importService.importProject(principal.getName(), file.getBytes());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Project imported successfully", result));
    }

    /** Returns the file itself (not the ApiResponse wrapper) so it can be imported again unchanged. */
    @GetMapping("/{projectId}/export")
    public ResponseEntity<ProjectFile> export(@PathVariable("projectId") Long projectId, Principal principal) {
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"project-" + projectId + ".json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(exportService.export(principal.getName(), projectId));
    }
}
