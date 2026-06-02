package com.example.imagetopdf.service;

import com.example.imagetopdf.dto.CoordinateOrigin;
import com.example.imagetopdf.dto.ImagePlacement;
import com.example.imagetopdf.dto.PdfRequest;
import com.example.imagetopdf.dto.PdfResponse;
import com.example.imagetopdf.dto.PdfUnit;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
public class ImageToPdfService {

    private final String outputDir;
    public ImageToPdfService(@Value("${app.pdf.output-dir:data/output}") String outputDir) {
        this.outputDir = outputDir;
    }
    public PdfResponse createPdf(PdfRequest request) throws IOException {
        validateRequest(request);

        PdfUnit unit = request.unit() == null ? PdfUnit.INCH : request.unit();

        float pageWidthPt = toPoint(request.pageWidth(), unit);
        float pageHeightPt = toPoint(request.pageHeight(), unit);

        String outputFileName = buildOutputFileName(request.outputFileName());

        Path outputDirectory = Path.of(outputDir);
        Files.createDirectories(outputDirectory);

        Path outputPath = outputDirectory.resolve(outputFileName).normalize();

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage(new PDRectangle(pageWidthPt, pageHeightPt));
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {

                List<ImagePlacement> images = request.images();

                System.out.println("Total images: " + images.size());
                System.out.println("Unit: " + unit);
                System.out.println("Page size: " + request.pageWidth() + " x " + request.pageHeight() + " " + unit);
                System.out.println("Page size in point: " + pageWidthPt + " x " + pageHeightPt);

                for (int i = 0; i < images.size(); i++) {
                    ImagePlacement item = images.get(i);

                    validateImageItem(item, i);

                    float xPt = toPoint(item.x(), unit);
                    float yPt = toPoint(item.y(), unit);
                    float widthPt = toPoint(item.width(), unit);
                    float heightPt = toPoint(item.height(), unit);

                    validateImagePosition(
                            pageWidthPt,
                            pageHeightPt,
                            xPt,
                            yPt,
                            widthPt,
                            heightPt,
                            i
                    );

                    Path imagePath = Path.of(item.imagePath()).normalize();

                    if (!Files.isRegularFile(imagePath)) {
                        throw new IOException(
                                "Image file not found at index " + i + ": " + imagePath.toAbsolutePath()
                        );
                    }

                    PDImageXObject image = PDImageXObject.createFromFileByExtension(
                            imagePath.toFile(),
                            document
                    );

                    float pdfY = convertYToPdfCoordinate(
                            request.coordinateOrigin(),
                            pageHeightPt,
                            yPt,
                            heightPt
                    );

                    System.out.println("Drawing image index = " + i);
                    System.out.println("Path = " + imagePath.toAbsolutePath());
                    System.out.println("Input x=" + item.x() + ", y=" + item.y()
                            + ", width=" + item.width() + ", height=" + item.height() + " " + unit);
                    System.out.println("PDF x=" + xPt + ", y=" + pdfY
                            + ", width=" + widthPt + ", height=" + heightPt + " pt");

                    contentStream.drawImage(
                            image,
                            xPt,
                            pdfY,
                            widthPt,
                            heightPt
                    );
                }
            }

            document.save(outputPath.toFile());
        }

        return new PdfResponse(
                "PDF created successfully",
                outputFileName,
                outputPath.toAbsolutePath().toString()
        );
    }

    private float toPoint(float value, PdfUnit unit) {
        if (unit == null || unit == PdfUnit.POINT) {
            return value;
        }

        return switch (unit) {
            case INCH -> value * 72f;
            case MM -> value * 72f / 25.4f;
            default -> throw new IllegalStateException("Unexpected value: " + unit);
        };
    }

    private float convertYToPdfCoordinate(
            CoordinateOrigin coordinateOrigin,
            float pageHeightPt,
            float yPt,
            float heightPt
    ) {
        CoordinateOrigin origin = coordinateOrigin == null
                ? CoordinateOrigin.TOP_LEFT
                : coordinateOrigin;

        if (origin == CoordinateOrigin.BOTTOM_LEFT) {
            return yPt;
        }

        // FE/canvas: gốc tọa độ ở trên-trái
        // PDF: gốc tọa độ ở dưới-trái
        return pageHeightPt - yPt - heightPt;
    }

    private void validateRequest(PdfRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request must not be null");
        }

        if (request.pageWidth() <= 0 || request.pageHeight() <= 0) {
            throw new IllegalArgumentException("pageWidth and pageHeight must be greater than 0");
        }

        if (request.images() == null || request.images().isEmpty()) {
            throw new IllegalArgumentException("images must not be empty");
        }
    }

    private void validateImageItem(ImagePlacement item, int index) {
        if (item == null) {
            throw new IllegalArgumentException("Image item at index " + index + " must not be null");
        }

        if (item.imagePath() == null || item.imagePath().isBlank()) {
            throw new IllegalArgumentException("imagePath at index " + index + " must not be blank");
        }

        if (item.x() < 0 || item.y() < 0) {
            throw new IllegalArgumentException("x and y at index " + index + " must be greater than or equal to 0");
        }

        if (item.width() <= 0 || item.height() <= 0) {
            throw new IllegalArgumentException("width and height at index " + index + " must be greater than 0");
        }
    }

    private void validateImagePosition(
            float pageWidthPt,
            float pageHeightPt,
            float xPt,
            float yPt,
            float widthPt,
            float heightPt,
            int index
    ) {
        if (xPt + widthPt > pageWidthPt) {
            throw new IllegalArgumentException(
                    "Image at index " + index + " exceeds page width. "
                            + "x + width = " + (xPt + widthPt)
                            + " pt, pageWidth = " + pageWidthPt + " pt"
            );
        }

        if (yPt + heightPt > pageHeightPt) {
            throw new IllegalArgumentException(
                    "Image at index " + index + " exceeds page height. "
                            + "y + height = " + (yPt + heightPt)
                            + " pt, pageHeight = " + pageHeightPt + " pt"
            );
        }
    }

    private String buildOutputFileName(String outputFileName) {
        String fileName;

        if (outputFileName == null || outputFileName.isBlank()) {
            fileName = "generated-" + UUID.randomUUID() + ".pdf";
        } else {
            fileName = Path.of(outputFileName).getFileName().toString();
        }

        if (!fileName.toLowerCase().endsWith(".pdf")) {
            fileName = fileName + ".pdf";
        }

        return fileName;
    }
}