package com.eventagent.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ProcessingResult {
    private final boolean success;
    private final String data;
    private final String error;

    public static ProcessingResult success(String data) {
        return new ProcessingResult(true, data, null);
    }

    public static ProcessingResult failure(String error) {
        return new ProcessingResult(false, null, error);
    }
}
