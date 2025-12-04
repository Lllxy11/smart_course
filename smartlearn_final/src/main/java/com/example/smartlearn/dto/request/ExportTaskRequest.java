package com.example.smartlearn.dto.request;

public class ExportTaskRequest {

    private String format;
    private Boolean includeFeedback = Boolean.TRUE;
    private Boolean notify = Boolean.FALSE;

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Boolean getIncludeFeedback() {
        return includeFeedback;
    }

    public void setIncludeFeedback(Boolean includeFeedback) {
        this.includeFeedback = includeFeedback;
    }

    public Boolean getNotify() {
        return notify;
    }

    public void setNotify(Boolean notify) {
        this.notify = notify;
    }
}




















