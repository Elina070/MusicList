
package edu.java.app.database;

import java.sql.*;

public final class DatabaseConnection {

    private static final String URL = "jdbc:sqlite:musiclist.db";

    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection(URL);

        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }

        return c;
    }

    public static void initialize() throws SQLException {

        try (Connection c = getConnection();
             Statement s = c.createStatement()) {

            // Пользователи
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "login TEXT NOT NULL UNIQUE," +
                    "password_hash TEXT," +
                    "password_salt TEXT)"
            );

            // Добавляем поля пароля в существующую БД,
            // не удаляя уже зарегистрированные аккаунты.
            addColumnIfMissing(
                    c, "users", "password_hash", "TEXT"
            );

            addColumnIfMissing(
                    c, "users", "password_salt", "TEXT"
            );

            // Таблицы коллекций
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS collections(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL UNIQUE," +
                    "creator_id INTEGER NOT NULL REFERENCES users(id)," +
                    "password_hash TEXT NOT NULL," +
                    "password_salt TEXT NOT NULL," +
                    "password_version INTEGER NOT NULL DEFAULT 1)"
            );

            // Пользователи, получившие доступ к коллекциям
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS collection_access(" +
                    "user_id INTEGER NOT NULL REFERENCES users(id)," +
                    "collection_id INTEGER NOT NULL REFERENCES collections(id) ON DELETE CASCADE," +
                    "password_version INTEGER NOT NULL," +
                    "granted_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                    "PRIMARY KEY(user_id, collection_id))"
            );

            // Музыкальные группы
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS music_groups(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "collection_id INTEGER NOT NULL REFERENCES collections(id) ON DELETE CASCADE," +
                    "name TEXT NOT NULL," +
                    "rating INTEGER NOT NULL DEFAULT 1 CHECK(rating BETWEEN 1 AND 5)," +
                    "hit TEXT," +
                    "year INTEGER," +
                    "leader TEXT)"
            );

            // Участники групп
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS members(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "group_id INTEGER NOT NULL REFERENCES music_groups(id) ON DELETE CASCADE," +
                    "full_name TEXT," +
                    "birth_date TEXT," +
                    "role TEXT)"
            );

            // Концертные туры
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS tours(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "group_id INTEGER NOT NULL REFERENCES music_groups(id) ON DELETE CASCADE," +
                    "event_date TEXT," +
                    "city TEXT," +
                    "show_time TEXT)"
            );

            // Плейлисты
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS playlists(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "group_id INTEGER NOT NULL REFERENCES music_groups(id) ON DELETE CASCADE," +
                    "name TEXT NOT NULL)"
            );

            // Песни
            s.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS songs(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "playlist_id INTEGER NOT NULL REFERENCES playlists(id) ON DELETE CASCADE," +
                    "title TEXT NOT NULL)"
            );
        }
    }

    /**
     * Проверяет наличие столбца в таблице.
     * Если столбца нет — добавляет его.
     */
    private static void addColumnIfMissing(
            Connection c,
            String table,
            String column,
            String type
    ) throws SQLException {

        boolean exists = false;

        try (Statement s = c.createStatement();
             ResultSet r = s.executeQuery(
                     "PRAGMA table_info(" + table + ")"
             )) {

            while (r.next()) {
                if (column.equalsIgnoreCase(r.getString("name"))) {
                    exists = true;
                    break;
                }
            }
        }

        if (!exists) {
            try (Statement s = c.createStatement()) {
                s.executeUpdate(
                        "ALTER TABLE " + table +
                        " ADD COLUMN " + column + " " + type
                );
            }
        }
    }
}
