package com.example.imagetopdf.dto;

public record ImagePlacement(
        String imagePath,

        // x, y, width, height sẽ theo unit của request: INCH, MM hoặc POINT
        float x,
        float y,
        float width,
        float height
) {
}