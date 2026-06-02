package com.example.imagetopdf.controller;

import com.example.imagetopdf.dto.PdfRequest;
import com.example.imagetopdf.dto.PdfResponse;
import com.example.imagetopdf.service.ImageToPdfService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/pdfs")
public class PdfController {

    private final ImageToPdfService imageToPdfService;

    public PdfController(ImageToPdfService imageToPdfService) {
        this.imageToPdfService = imageToPdfService;
    }

    @PostMapping("/from-images")
    public ResponseEntity<PdfResponse> createPdfFromImages(
            @RequestBody PdfRequest request
    ) throws IOException {

        PdfResponse response = imageToPdfService.createPdf(request);

        return ResponseEntity.ok(response);
    }
}