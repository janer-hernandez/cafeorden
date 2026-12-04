package com.cafeorden.desktop.model;

import java.util.Collections;
import java.util.List;

/**
 * Contrato uniforme de respuestas de error del backend (RNF-02).
 */
public class ApiErrorResponse {
    private String code;
    private String message;
    private List<ErrorDetail> details;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<ErrorDetail> getDetails() {
        return details == null ? Collections.emptyList() : details;
    }

    public void setDetails(List<ErrorDetail> details) {
        this.details = details;
    }

    /**
     * Detalle individual de un error reportado por el backend.
     */
    public static class ErrorDetail {
        private String field;
        private String reason;

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
