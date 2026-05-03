package com.example.Evidencije.controller;

import com.example.Evidencije.service.ExcelService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/excel")
@CrossOrigin(origins = "*")
public class ExcelController {
    private final ExcelService excelService;

    public ExcelController(ExcelService excelService) {
        this.excelService=excelService;
    }

    @PostMapping("/upload")
    public String upload(@RequestParam("files") List<MultipartFile> files) {
        for (MultipartFile file : files) {
            excelService.processFile(file);
        }

        excelService.regenerateNotifications();

        return "Upload successful";
    }
}
