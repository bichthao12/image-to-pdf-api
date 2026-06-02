package com.example.imagetopdf.dto;

import java.util.List;

public record PdfRequest(
        String outputFileName,

        // Đơn vị của toàn bộ page và image: INCH, MM hoặc POINT
        PdfUnit unit,

        float pageWidth,
        float pageHeight,

        CoordinateOrigin coordinateOrigin,

        List<ImagePlacement> images
) {
}