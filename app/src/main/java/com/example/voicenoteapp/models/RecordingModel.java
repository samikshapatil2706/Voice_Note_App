package com.example.voicenoteapp.models;

import java.util.Date;

public class RecordingModel {
    private int id;
    private String fileName;
    private String filePath;
    private long duration;
    private Date dateCreated;
    private String textTranscript;
    private int userId;

    public RecordingModel() {}

    public RecordingModel(String fileName, String filePath, long duration, Date dateCreated, String textTranscript, int userId) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.duration = duration;
        this.dateCreated = dateCreated;
        this.textTranscript = textTranscript;
        this.userId = userId;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public long getDuration() { return duration; }
    public void setDuration(long duration) { this.duration = duration; }

    public Date getDateCreated() { return dateCreated; }
    public void setDateCreated(Date dateCreated) { this.dateCreated = dateCreated; }

    public String getTextTranscript() { return textTranscript; }
    public void setTextTranscript(String textTranscript) { this.textTranscript = textTranscript; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
}