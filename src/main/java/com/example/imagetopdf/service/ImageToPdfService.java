package com.example.imagetopdf.service;

import com.example.imagetopdf.dto.CoordinateOrigin;
import com.example.imagetopdf.dto.ImagePlacement;
import com.example.imagetopdf.dto.PdfRequest;
import com.example.imagetopdf.dto.PdfResponse;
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

    @Value("${app.pdf.output-dir}")
    private String outputDir;

    public PdfResponse createPdf(PdfRequest request) throws IOException {
        validateRequest(request);

        String outputFileName = buildOutputFileName(request.outputFileName());

        Path outputDirectory = Path.of(outputDir);
        Files.createDirectories(outputDirectory);

        Path outputPath = outputDirectory.resolve(outputFileName).normalize();

        try (PDDocument document = new PDDocument()) {
            PDRectangle pageSize = new PDRectangle(
                    request.pageWidth(),
                    request.pageHeight()
            );

            PDPage page = new PDPage(pageSize);
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                for (int i = 0; i < request.images().size(); i++) {
                    ImagePlacement item = request.images().get(i);

                    validateImageItem(request, item, i);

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

                    float pdfX = item.x();
                    float pdfY = convertY(request, item);

                    contentStream.drawImage(
                            image,
                            pdfX,
                            pdfY,
                            item.width(),
                            item.height()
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

    private float convertY(PdfRequest request, ImagePlacement item) {
        CoordinateOrigin origin = request.coordinateOrigin() == null
                ? CoordinateOrigin.TOP_LEFT
                : request.coordinateOrigin();

        if (origin == CoordinateOrigin.BOTTOM_LEFT) {
            return item.y();
        }

        return request.pageHeight() - item.y() - item.height();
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

    private void validateRequest(PdfRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request must not be null");
        }

        if (request.pageWidth() <= 0 || request.pageHeight() <= 0) {
            throw new IllegalArgumentException("pageWidth and pageHeight must be greater than 0");
        }

        List<ImagePlacement> images = request.images();

        if (images == null || images.isEmpty()) {
            throw new IllegalArgumentException("images must not be empty");
        }
    }

    private void validateImageItem(PdfRequest request, ImagePlacement item, int index) {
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

        if (item.x() + item.width() > request.pageWidth()) {
            throw new IllegalArgumentException("Image item at index " + index + " exceeds page width");
        }

        if (item.y() + item.height() > request.pageHeight()) {
            throw new IllegalArgumentException("Image item at index " + index + " exceeds page height");
        }
    }
}