package com.example.imagetopdf.dto;

public record ImagePlacement(
        String imagePath,
        float x,
        float y,
        float width,
        float height
) {
}