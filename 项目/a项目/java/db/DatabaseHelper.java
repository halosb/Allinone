package com.cdcas.textbook.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.cdcas.textbook.model.Note;
import com.cdcas.textbook.model.User;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "memo_app.db";
    private static final int DATABASE_VERSION = 4;

    // 用户表
    private static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USERNAME = "username";
    private static final String COL_PASSWORD = "password";
    private static final String COL_IS_FIRST_LOGIN = "is_first_login";
    private static final String COL_TOTP_SECRET = "totp_secret";
    private static final String COL_ENCRYPT_PASSWORD_HASH = "encrypt_password_hash";

    // 备忘录表
    private static final String TABLE_NOTES = "notes";
    private static final String COL_NOTE_ID = "id";
    private static final String COL_NOTE_TITLE = "title";
    private static final String COL_NOTE_CONTENT = "content";
    private static final String COL_NOTE_CREATED_AT = "created_at";
    private static final String COL_NOTE_UPDATED_AT = "updated_at";
    private static final String COL_NOTE_IS_ENCRYPTED = "is_encrypted";
    private static final String COL_NOTE_IS_PINNED = "is_pinned";
    private static final String COL_NOTE_REMINDER_TIME = "reminder_time";

    // 设置表
    private static final String TABLE_SETTINGS = "settings";
    private static final String COL_SETTING_KEY = "key";
    private static final String COL_SETTING_VALUE = "value";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 创建用户表
        String createUserTable = "CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USERNAME + " TEXT UNIQUE NOT NULL, "
                + COL_PASSWORD + " TEXT NOT NULL, "
                + COL_IS_FIRST_LOGIN + " INTEGER DEFAULT 1, "
                + COL_TOTP_SECRET + " TEXT, "
                + COL_ENCRYPT_PASSWORD_HASH + " TEXT)";
        db.execSQL(createUserTable);

        // 插入默认管理员账号
        String insertDefaultUser = "INSERT INTO " + TABLE_USERS + " ("
                + COL_USERNAME + ", " + COL_PASSWORD + ", " + COL_IS_FIRST_LOGIN + ") "
                + "VALUES ('admin', '123456', 1)";
        db.execSQL(insertDefaultUser);

        // 创建备忘录表
        String createNotesTable = "CREATE TABLE " + TABLE_NOTES + " ("
                + COL_NOTE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NOTE_TITLE + " TEXT NOT NULL, "
                + COL_NOTE_CONTENT + " TEXT, "
                + COL_NOTE_CREATED_AT + " TEXT NOT NULL, "
                + COL_NOTE_UPDATED_AT + " TEXT NOT NULL, "
                + COL_NOTE_IS_ENCRYPTED + " INTEGER DEFAULT 0, "
                + COL_NOTE_IS_PINNED + " INTEGER DEFAULT 0, "
                + COL_NOTE_REMINDER_TIME + " TEXT)";
        db.execSQL(createNotesTable);

        // 创建设置表
        String createSettingsTable = "CREATE TABLE " + TABLE_SETTINGS + " ("
                + COL_SETTING_KEY + " TEXT PRIMARY KEY, "
                + COL_SETTING_VALUE + " TEXT)";
        db.execSQL(createSettingsTable);

        // 插入默认歌单号
        String insertDefaultPlaylist = "INSERT INTO " + TABLE_SETTINGS + " ("
                + COL_SETTING_KEY + ", " + COL_SETTING_VALUE + ") "
                + "VALUES ('playlist_id', '13481188088')";
        db.execSQL(insertDefaultPlaylist);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // 添加 totp_secret 列
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_TOTP_SECRET + " TEXT");
            } catch (Exception ignored) {}
        }
        if (oldVersion < 3) {
            // 清除旧的hex格式TOTP密钥（新版本使用Base32编码，与旧格式不兼容）
            // 用户需要重新设置两步验证
            try {
                ContentValues values = new ContentValues();
                values.putNull(COL_TOTP_SECRET);
                db.update(TABLE_USERS, values, null, null);
            } catch (Exception ignored) {}
        }
        if (oldVersion < 4) {
            // 添加加密密码哈希字段
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN encrypt_password_hash TEXT");
            } catch (Exception ignored) {}
        }
    }

    // ==================== 用户操作 ====================

    public User getUser(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null,
                COL_USERNAME + "=?", new String[]{username},
                null, null, null);
        User user = null;
        if (cursor != null && cursor.moveToFirst()) {
            user = new User();
            user.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)));
            user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)));
            user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD)));
            user.setFirstLogin(cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_FIRST_LOGIN)) == 1);
            cursor.close();
        }
        return user;
    }

    public boolean checkLogin(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null,
                COL_USERNAME + "=? AND " + COL_PASSWORD + "=?",
                new String[]{username, password},
                null, null, null);
        boolean result = cursor != null && cursor.moveToFirst();
        if (cursor != null) cursor.close();
        return result;
    }

    public void updateUser(String oldUsername, String newUsername, String newPassword) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USERNAME, newUsername);
        values.put(COL_PASSWORD, newPassword);
        values.put(COL_IS_FIRST_LOGIN, 0);
        db.update(TABLE_USERS, values, COL_USERNAME + "=?", new String[]{oldUsername});
    }

    // ==================== 2FA 操作 ====================

    public void saveTotpSecret(String username, String secret) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TOTP_SECRET, secret);
        db.update(TABLE_USERS, values, COL_USERNAME + "=?", new String[]{username});
    }

    public String getTotpSecret(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_TOTP_SECRET},
                COL_USERNAME + "=?", new String[]{username},
                null, null, null);
        String secret = null;
        if (cursor != null && cursor.moveToFirst()) {
            secret = cursor.getString(0);
            cursor.close();
        }
        return secret;
    }

    public void resetPassword(String username, String newPassword) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PASSWORD, newPassword);
        db.update(TABLE_USERS, values, COL_USERNAME + "=?", new String[]{username});
    }

    // ==================== 加密密码操作 ====================

    /**
     * 保存加密密码哈希
     */
    public void saveEncryptPasswordHash(String username, String passwordHash) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_ENCRYPT_PASSWORD_HASH, passwordHash);
        db.update(TABLE_USERS, values, COL_USERNAME + "=?", new String[]{username});
    }

    /**
     * 获取加密密码哈希
     */
    public String getEncryptPasswordHash(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_ENCRYPT_PASSWORD_HASH},
                COL_USERNAME + "=?", new String[]{username},
                null, null, null);
        String hash = null;
        if (cursor != null && cursor.moveToFirst()) {
            hash = cursor.getString(0);
            cursor.close();
        }
        return hash;
    }

    /**
     * 检查是否已设置加密密码
     */
    public boolean hasEncryptPassword(String username) {
        String hash = getEncryptPasswordHash(username);
        return hash != null && !hash.isEmpty();
    }

    // ==================== 备忘录操作 ====================

    public long insertNote(Note note) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_TITLE, note.getTitle());
        values.put(COL_NOTE_CONTENT, note.getContent());
        values.put(COL_NOTE_CREATED_AT, note.getCreatedAt());
        values.put(COL_NOTE_UPDATED_AT, note.getUpdatedAt());
        values.put(COL_NOTE_IS_ENCRYPTED, note.isEncrypted() ? 1 : 0);
        values.put(COL_NOTE_IS_PINNED, note.isPinned() ? 1 : 0);
        values.put(COL_NOTE_REMINDER_TIME, note.getReminderTime());
        return db.insert(TABLE_NOTES, null, values);
    }

    public int updateNote(Note note) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_TITLE, note.getTitle());
        values.put(COL_NOTE_CONTENT, note.getContent());
        values.put(COL_NOTE_UPDATED_AT, note.getUpdatedAt());
        values.put(COL_NOTE_IS_ENCRYPTED, note.isEncrypted() ? 1 : 0);
        values.put(COL_NOTE_IS_PINNED, note.isPinned() ? 1 : 0);
        values.put(COL_NOTE_REMINDER_TIME, note.getReminderTime());
        return db.update(TABLE_NOTES, values, COL_NOTE_ID + "=?",
                new String[]{String.valueOf(note.getId())});
    }

    public void deleteNote(int noteId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTES, COL_NOTE_ID + "=?", new String[]{String.valueOf(noteId)});
    }

    public List<Note> getAllNotes() {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_NOTES, null, null, null, null, null,
                COL_NOTE_IS_PINNED + " DESC, " + COL_NOTE_UPDATED_AT + " DESC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                Note note = new Note();
                note.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_ID)));
                note.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_TITLE)));
                note.setContent(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_CONTENT)));
                note.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_CREATED_AT)));
                note.setUpdatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_UPDATED_AT)));
                note.setEncrypted(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_IS_ENCRYPTED)) == 1);
                note.setPinned(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_IS_PINNED)) == 1);
                note.setReminderTime(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_REMINDER_TIME)));
                notes.add(note);
            }
            cursor.close();
        }
        return notes;
    }

    public Note getNoteById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_NOTES, null, COL_NOTE_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);
        Note note = null;
        if (cursor != null && cursor.moveToFirst()) {
            note = new Note();
            note.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_ID)));
            note.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_TITLE)));
            note.setContent(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_CONTENT)));
            note.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_CREATED_AT)));
            note.setUpdatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_UPDATED_AT)));
            note.setEncrypted(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_IS_ENCRYPTED)) == 1);
            note.setPinned(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_IS_PINNED)) == 1);
            note.setReminderTime(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_REMINDER_TIME)));
            cursor.close();
        }
        return note;
    }

    // ==================== 设置操作 ====================

    public String getSetting(String key) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_SETTINGS, new String[]{COL_SETTING_VALUE},
                COL_SETTING_KEY + "=?", new String[]{key},
                null, null, null);
        String value = null;
        if (cursor != null && cursor.moveToFirst()) {
            value = cursor.getString(0);
            cursor.close();
        }
        return value;
    }

    public void updateSetting(String key, String value) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_SETTING_KEY, key);
        values.put(COL_SETTING_VALUE, value);
        int rows = db.update(TABLE_SETTINGS, values, COL_SETTING_KEY + "=?", new String[]{key});
        if (rows == 0) {
            db.insert(TABLE_SETTINGS, null, values);
        }
    }
}
