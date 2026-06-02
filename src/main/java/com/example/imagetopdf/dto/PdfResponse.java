package com.example.imagetopdf.dto;

public record PdfResponse(
        String message,
        String fileName,
        String absolutePath
) {
}