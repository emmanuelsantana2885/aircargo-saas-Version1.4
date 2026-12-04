package com.aircargo.loadplanningservice.infrastructure.service;

import com.aircargo.loadplanningservice.application.dto.LoadPlanningImportResultDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface LoadPlanningImportService {
    LoadPlanningImportResultDTO importLoadPlanning(MultipartFile file) throws IOException;
}
