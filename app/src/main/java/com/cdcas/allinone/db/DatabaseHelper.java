package com.cdcas.allinone.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.cdcas.allinone.chat.ChatConversation;
import com.cdcas.allinone.chat.ChatMessage;
import com.cdcas.allinone.model.Expense;
import com.cdcas.allinone.model.Note;
import com.cdcas.allinone.model.Todo;
import com.cdcas.allinone.model.User;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "allinone.db";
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

    // 待办事项表
    private static final String TABLE_TODOS = "todos";
    private static final String COL_TODO_ID = "id";
    private static final String COL_TODO_TITLE = "title";
    private static final String COL_TODO_COMPLETED = "completed";
    private static final String COL_TODO_CREATED_AT = "created_at";

    // 记账本表
    private static final String TABLE_EXPENSES = "expenses";
    private static final String COL_EXPENSE_ID = "id";
    private static final String COL_EXPENSE_AMOUNT = "amount";
    private static final String COL_EXPENSE_NOTE = "note";
    private static final String COL_EXPENSE_IS_INCOME = "is_income";
    private static final String COL_EXPENSE_CREATED_AT = "created_at";

    // 设置表
    private static final String TABLE_SETTINGS = "settings";
    private static final String COL_SETTING_KEY = "key";
    private static final String COL_SETTING_VALUE = "value";

    // AI聊天会话表
    private static final String TABLE_CHAT_CONVERSATIONS = "chat_conversations";
    private static final String COL_CONV_ID = "id";
    private static final String COL_CONV_TITLE = "title";
    private static final String COL_CONV_CREATED_AT = "created_at";
    private static final String COL_CONV_UPDATED_AT = "updated_at";

    // AI聊天消息表
    private static final String TABLE_CHAT_MESSAGES = "chat_messages";
    private static final String COL_MSG_ID = "id";
    private static final String COL_MSG_CONV_ID = "conversation_id";
    private static final String COL_MSG_ROLE = "role";
    private static final String COL_MSG_CONTENT = "content";
    private static final String COL_MSG_THINKING_TIME = "thinking_time_ms";
    private static final String COL_MSG_CREATED_AT = "created_at";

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

        // 创建待办事项表
        String createTodosTable = "CREATE TABLE " + TABLE_TODOS + " ("
                + COL_TODO_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TODO_TITLE + " TEXT NOT NULL, "
                + COL_TODO_COMPLETED + " INTEGER DEFAULT 0, "
                + COL_TODO_CREATED_AT + " TEXT NOT NULL)";
        db.execSQL(createTodosTable);

        // 创建记账本表
        String createExpensesTable = "CREATE TABLE " + TABLE_EXPENSES + " ("
                + COL_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EXPENSE_AMOUNT + " REAL NOT NULL, "
                + COL_EXPENSE_NOTE + " TEXT, "
                + COL_EXPENSE_IS_INCOME + " INTEGER DEFAULT 0, "
                + COL_EXPENSE_CREATED_AT + " TEXT NOT NULL)";
        db.execSQL(createExpensesTable);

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

        // 创建AI聊天会话表
        String createConvTable = "CREATE TABLE " + TABLE_CHAT_CONVERSATIONS + " ("
                + COL_CONV_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CONV_TITLE + " TEXT NOT NULL, "
                + COL_CONV_CREATED_AT + " TEXT NOT NULL, "
                + COL_CONV_UPDATED_AT + " TEXT NOT NULL)";
        db.execSQL(createConvTable);

        // 创建AI聊天消息表
        String createMsgTable = "CREATE TABLE " + TABLE_CHAT_MESSAGES + " ("
                + COL_MSG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MSG_CONV_ID + " INTEGER NOT NULL, "
                + COL_MSG_ROLE + " INTEGER NOT NULL, "
                + COL_MSG_CONTENT + " TEXT NOT NULL, "
                + COL_MSG_THINKING_TIME + " INTEGER DEFAULT 0, "
                + COL_MSG_CREATED_AT + " TEXT NOT NULL, "
                + "FOREIGN KEY(" + COL_MSG_CONV_ID + ") REFERENCES " + TABLE_CHAT_CONVERSATIONS + "(" + COL_CONV_ID + "))";
        db.execSQL(createMsgTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // v2: 新增待办事项表
            String createTodosTable = "CREATE TABLE IF NOT EXISTS " + TABLE_TODOS + " ("
                    + COL_TODO_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_TODO_TITLE + " TEXT NOT NULL, "
                    + COL_TODO_COMPLETED + " INTEGER DEFAULT 0, "
                    + COL_TODO_CREATED_AT + " TEXT NOT NULL)";
            db.execSQL(createTodosTable);
        }
        if (oldVersion < 3) {
            // v3: 新增记账本表
            String createExpensesTable = "CREATE TABLE IF NOT EXISTS " + TABLE_EXPENSES + " ("
                    + COL_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_EXPENSE_AMOUNT + " REAL NOT NULL, "
                    + COL_EXPENSE_NOTE + " TEXT, "
                    + COL_EXPENSE_IS_INCOME + " INTEGER DEFAULT 0, "
                    + COL_EXPENSE_CREATED_AT + " TEXT NOT NULL)";
            db.execSQL(createExpensesTable);
        }
        if (oldVersion < 4) {
            // v4: 新增AI聊天表
            String createConvTable = "CREATE TABLE IF NOT EXISTS " + TABLE_CHAT_CONVERSATIONS + " ("
                    + COL_CONV_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_CONV_TITLE + " TEXT NOT NULL, "
                    + COL_CONV_CREATED_AT + " TEXT NOT NULL, "
                    + COL_CONV_UPDATED_AT + " TEXT NOT NULL)";
            db.execSQL(createConvTable);

            String createMsgTable = "CREATE TABLE IF NOT EXISTS " + TABLE_CHAT_MESSAGES + " ("
                    + COL_MSG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_MSG_CONV_ID + " INTEGER NOT NULL, "
                    + COL_MSG_ROLE + " INTEGER NOT NULL, "
                    + COL_MSG_CONTENT + " TEXT NOT NULL, "
                    + COL_MSG_THINKING_TIME + " INTEGER DEFAULT 0, "
                    + COL_MSG_CREATED_AT + " TEXT NOT NULL, "
                    + "FOREIGN KEY(" + COL_MSG_CONV_ID + ") REFERENCES " + TABLE_CHAT_CONVERSATIONS + "(" + COL_CONV_ID + "))";
            db.execSQL(createMsgTable);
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

    public void saveEncryptPasswordHash(String username, String passwordHash) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_ENCRYPT_PASSWORD_HASH, passwordHash);
        db.update(TABLE_USERS, values, COL_USERNAME + "=?", new String[]{username});
    }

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

    // ==================== 待办事项操作 ====================

    public long insertTodo(Todo todo) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TODO_TITLE, todo.getTitle());
        values.put(COL_TODO_COMPLETED, todo.isCompleted() ? 1 : 0);
        values.put(COL_TODO_CREATED_AT, todo.getCreatedAt());
        return db.insert(TABLE_TODOS, null, values);
    }

    public void updateTodo(Todo todo) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TODO_TITLE, todo.getTitle());
        values.put(COL_TODO_COMPLETED, todo.isCompleted() ? 1 : 0);
        db.update(TABLE_TODOS, values, COL_TODO_ID + "=?",
                new String[]{String.valueOf(todo.getId())});
    }

    public void deleteTodo(int todoId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_TODOS, COL_TODO_ID + "=?", new String[]{String.valueOf(todoId)});
    }

    public List<Todo> getAllTodos() {
        List<Todo> todos = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_TODOS, null, null, null, null, null,
                COL_TODO_COMPLETED + " ASC, " + COL_TODO_CREATED_AT + " DESC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                Todo todo = new Todo();
                todo.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_TODO_ID)));
                todo.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_TODO_TITLE)));
                todo.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(COL_TODO_COMPLETED)) == 1);
                todo.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_TODO_CREATED_AT)));
                todos.add(todo);
            }
            cursor.close();
        }
        return todos;
    }

    // ==================== 记账本操作 ====================

    public long insertExpense(Expense expense) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_EXPENSE_AMOUNT, expense.getAmount());
        values.put(COL_EXPENSE_NOTE, expense.getNote());
        values.put(COL_EXPENSE_IS_INCOME, expense.isIncome() ? 1 : 0);
        values.put(COL_EXPENSE_CREATED_AT, expense.getCreatedAt());
        return db.insert(TABLE_EXPENSES, null, values);
    }

    public void deleteExpense(int expenseId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EXPENSES, COL_EXPENSE_ID + "=?", new String[]{String.valueOf(expenseId)});
    }

    public List<Expense> getAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, null, null, null, null, null,
                COL_EXPENSE_CREATED_AT + " DESC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                Expense expense = new Expense();
                expense.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COL_EXPENSE_ID)));
                expense.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COL_EXPENSE_AMOUNT)));
                expense.setNote(cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_NOTE)));
                expense.setIncome(cursor.getInt(cursor.getColumnIndexOrThrow(COL_EXPENSE_IS_INCOME)) == 1);
                expense.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_CREATED_AT)));
                expenses.add(expense);
            }
            cursor.close();
        }
        return expenses;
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

    // ==================== AI聊天会话操作 ====================

    public long insertConversation(ChatConversation conversation) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CONV_TITLE, conversation.getTitle());
        values.put(COL_CONV_CREATED_AT, conversation.getCreatedAt());
        values.put(COL_CONV_UPDATED_AT, conversation.getUpdatedAt());
        return db.insert(TABLE_CHAT_CONVERSATIONS, null, values);
    }

    public void updateConversationTitle(long id, String title) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CONV_TITLE, title);
        values.put(COL_CONV_UPDATED_AT, new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                java.util.Locale.getDefault()).format(new java.util.Date()));
        db.update(TABLE_CHAT_CONVERSATIONS, values, COL_CONV_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public void updateConversationTime(long id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CONV_UPDATED_AT, new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                java.util.Locale.getDefault()).format(new java.util.Date()));
        db.update(TABLE_CHAT_CONVERSATIONS, values, COL_CONV_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public List<ChatConversation> getAllConversations() {
        List<ChatConversation> conversations = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_CHAT_CONVERSATIONS, null, null, null, null, null,
                COL_CONV_UPDATED_AT + " DESC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                ChatConversation conv = new ChatConversation();
                conv.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_CONV_ID)));
                conv.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_CONV_TITLE)));
                conv.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_CONV_CREATED_AT)));
                conv.setUpdatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_CONV_UPDATED_AT)));
                conversations.add(conv);
            }
            cursor.close();
        }
        return conversations;
    }

    public void deleteConversation(long conversationId) {
        SQLiteDatabase db = getWritableDatabase();
        // 先删除该会话的所有消息
        db.delete(TABLE_CHAT_MESSAGES, COL_MSG_CONV_ID + "=?",
                new String[]{String.valueOf(conversationId)});
        // 再删除会话
        db.delete(TABLE_CHAT_CONVERSATIONS, COL_CONV_ID + "=?",
                new String[]{String.valueOf(conversationId)});
    }

    // ==================== AI聊天消息操作 ====================

    public long insertMessage(ChatMessage message) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MSG_CONV_ID, message.getConversationId());
        values.put(COL_MSG_ROLE, message.getRole());
        values.put(COL_MSG_CONTENT, message.getContent());
        values.put(COL_MSG_THINKING_TIME, message.getThinkingTimeMs());
        values.put(COL_MSG_CREATED_AT, message.getCreatedAt());
        return db.insert(TABLE_CHAT_MESSAGES, null, values);
    }

    public List<ChatMessage> getMessagesByConversationId(long conversationId) {
        List<ChatMessage> messages = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_CHAT_MESSAGES, null,
                COL_MSG_CONV_ID + "=?", new String[]{String.valueOf(conversationId)},
                null, null, COL_MSG_ID + " ASC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                ChatMessage msg = new ChatMessage(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_MSG_CONV_ID)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COL_MSG_ROLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_MSG_CONTENT)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_MSG_THINKING_TIME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_MSG_CREATED_AT))
                );
                msg.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_MSG_ID)));
                messages.add(msg);
            }
            cursor.close();
        }
        return messages;
    }

    public void deleteMessagesByConversationId(long conversationId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_CHAT_MESSAGES, COL_MSG_CONV_ID + "=?",
                new String[]{String.valueOf(conversationId)});
    }
}
