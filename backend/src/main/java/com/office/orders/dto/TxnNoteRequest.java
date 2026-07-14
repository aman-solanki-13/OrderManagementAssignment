package com.office.orders.dto;

import jakarta.validation.constraints.NotBlank;

public class TxnNoteRequest {
    @NotBlank
    private String value;

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
