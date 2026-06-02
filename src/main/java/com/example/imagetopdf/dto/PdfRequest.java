package com.example.imagetopdf.dto;

import java.util.List;

public record PdfRequest(
        String outputFileName,
        float pageWidth,
        float pageHeight,
        CoordinateOrigin coordinateOrigin,
        List<ImagePlacement> images
) {
}