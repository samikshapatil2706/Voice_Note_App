package com.example.voicenoteapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.voicenoteapp.models.RecordingModel;
import com.example.voicenoteapp.models.UserModel;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "VoiceNoteApp.db";
    private static final int DATABASE_VERSION = 1;

    // Users table
    private static final String TABLE_USERS = "users";
    private static final String COLUMN_USER_ID = "id";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_PASSWORD = "password";

    // Recordings table
    private static final String TABLE_RECORDINGS = "recordings";
    private static final String COLUMN_RECORDING_ID = "id";
    private static final String COLUMN_FILE_NAME = "file_name";
    private static final String COLUMN_FILE_PATH = "file_path";
    private static final String COLUMN_DURATION = "duration";
    private static final String COLUMN_DATE_CREATED = "date_created";
    private static final String COLUMN_TEXT_TRANSCRIPT = "text_transcript";
    private static final String COLUMN_USER_ID_FK = "user_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create users table
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COLUMN_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_USERNAME + " TEXT UNIQUE NOT NULL, " +
                COLUMN_EMAIL + " TEXT UNIQUE NOT NULL, " +
                COLUMN_PASSWORD + " TEXT NOT NULL)";
        db.execSQL(createUsersTable);

        // Create recordings table
        String createRecordingsTable = "CREATE TABLE " + TABLE_RECORDINGS + " (" +
                COLUMN_RECORDING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_FILE_NAME + " TEXT NOT NULL, " +
                COLUMN_FILE_PATH + " TEXT NOT NULL, " +
                COLUMN_DURATION + " INTEGER NOT NULL, " +
                COLUMN_DATE_CREATED + " INTEGER NOT NULL, " +
                COLUMN_TEXT_TRANSCRIPT + " TEXT, " +
                COLUMN_USER_ID_FK + " INTEGER, " +
                "FOREIGN KEY(" + COLUMN_USER_ID_FK + ") REFERENCES " + TABLE_USERS + "(" + COLUMN_USER_ID + "))";
        db.execSQL(createRecordingsTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECORDINGS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    // User operations
    public long addUser(UserModel user) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USERNAME, user.getUsername());
        values.put(COLUMN_EMAIL, user.getEmail());
        values.put(COLUMN_PASSWORD, user.getPassword());

        long id = db.insert(TABLE_USERS, null, values);
        db.close();
        return id;
    }

    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM " + TABLE_USERS + " WHERE " +
                COLUMN_USERNAME + " = ? AND " + COLUMN_PASSWORD + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{username, password});

        boolean exists = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return exists;
    }

    public int getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT " + COLUMN_USER_ID + " FROM " + TABLE_USERS +
                " WHERE " + COLUMN_USERNAME + " = ?";
        Cursor cursor = db.rawQuery(query, new String[]{username});

        int userId = -1;
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0);
        }
        cursor.close();
        db.close();
        return userId;
    }

    // Recording operations
    public long addRecording(RecordingModel recording) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FILE_NAME, recording.getFileName());
        values.put(COLUMN_FILE_PATH, recording.getFilePath());
        values.put(COLUMN_DURATION, recording.getDuration());
        values.put(COLUMN_DATE_CREATED, recording.getDateCreated().getTime());
        values.put(COLUMN_TEXT_TRANSCRIPT, recording.getTextTranscript());
        values.put(COLUMN_USER_ID_FK, recording.getUserId());

        long id = db.insert(TABLE_RECORDINGS, null, values);
        db.close();
        return id;
    }

    public List<RecordingModel> getRecordingsByUser(int userId) {
        List<RecordingModel> recordings = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + TABLE_RECORDINGS +
                " WHERE " + COLUMN_USER_ID_FK + " = ? ORDER BY " +
                COLUMN_DATE_CREATED + " DESC";
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            do {
                RecordingModel recording = new RecordingModel();
                recording.setId(cursor.getInt(0));
                recording.setFileName(cursor.getString(1));
                recording.setFilePath(cursor.getString(2));
                recording.setDuration(cursor.getLong(3));
                recording.setDateCreated(new Date(cursor.getLong(4)));
                recording.setTextTranscript(cursor.getString(5));
                recording.setUserId(cursor.getInt(6));
                recordings.add(recording);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return recordings;
    }

    public void deleteRecording(int recordingId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_RECORDINGS, COLUMN_RECORDING_ID + " = ?",
                new String[]{String.valueOf(recordingId)});
        db.close();
    }

    public void updateRecordingName(int recordingId, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FILE_NAME, newName);
        db.update(TABLE_RECORDINGS, values, COLUMN_RECORDING_ID + " = ?",
                new String[]{String.valueOf(recordingId)});
        db.close();
    }

    public void updateRecordingTranscript(int recordingId, String transcript) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TEXT_TRANSCRIPT, transcript);
        db.update(TABLE_RECORDINGS, values, COLUMN_RECORDING_ID + " = ?",
                new String[]{String.valueOf(recordingId)});
        db.close();
    }
    // Add this method to DatabaseHelper.java for debugging
    public void debugPrintAllRecordings() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_RECORDINGS, null);

        Log.d("Database", "Total recordings: " + cursor.getCount());
        while (cursor.moveToNext()) {
            Log.d("Database", "ID: " + cursor.getInt(0) +
                    ", Name: " + cursor.getString(1) +
                    ", Path: " + cursor.getString(2) +
                    ", UserId: " + cursor.getInt(6));
        }
        cursor.close();
        db.close();
    }
}