package edu.java.app.database;

import edu.java.app.model.*;
import java.sql.*;
import java.util.*;

/** SQL operations used by the application. */
public class DatabaseModel {

    public List<User> users() throws SQLException {
        List<User> out = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id,login FROM users ORDER BY login")) {
            while (r.next()) out.add(new User(r.getLong(1), r.getString(2)));
        }
        return out;
    }

    public User registerUser(String login, String password) throws SQLException {
        String clean = login == null ? "" : login.trim();
        validateAccount(clean, password);
        String salt = PasswordUtil.salt();
        String hash = PasswordUtil.hash(password, salt);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "INSERT INTO users(login,password_hash,password_salt) VALUES(?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, clean);
            p.setString(2, hash);
            p.setString(3, salt);
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                if (r.next()) return new User(r.getLong(1), clean);
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                throw new IllegalArgumentException("Аккаунт с таким логином уже существует.");
            }
            throw e;
        }
        throw new SQLException("Не удалось создать аккаунт.");
    }

    public User authenticateUser(String login, String password) throws SQLException {
        String clean = login == null ? "" : login.trim();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT id,login,password_hash,password_salt FROM users WHERE login=?")) {
            p.setString(1, clean);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                String hash = r.getString("password_hash");
                String salt = r.getString("password_salt");
                // null означает старый аккаунт, созданный до появления паролей.
                if (hash == null || salt == null) return null;
                if (!PasswordUtil.matches(password, salt, hash)) return null;
                return new User(r.getLong("id"), r.getString("login"));
            }
        }
    }



    /** Изменяет пароль аккаунта после проверки текущего пароля. */
    public void changePassword(long userId, String oldPassword, String newPassword)
            throws SQLException {
        if (newPassword == null || newPassword.length() < 4) {
            throw new IllegalArgumentException("Новый пароль должен содержать минимум 4 символа.");
        }

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement q = c.prepareStatement(
                     "SELECT password_hash,password_salt FROM users WHERE id=?")) {
            q.setLong(1, userId);
            try (ResultSet r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Аккаунт не найден.");
                String hash = r.getString("password_hash");
                String salt = r.getString("password_salt");
                if (hash == null || salt == null
                        || !PasswordUtil.matches(oldPassword, salt, hash)) {
                    throw new SecurityException("Неверный текущий пароль.");
                }
            }
        }

        String salt = PasswordUtil.salt();
        String hash = PasswordUtil.hash(newPassword, salt);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE users SET password_hash=?,password_salt=? WHERE id=?")) {
            p.setString(1, hash);
            p.setString(2, salt);
            p.setLong(3, userId);
            if (p.executeUpdate() != 1) throw new SQLException("Не удалось изменить пароль.");
        }
    }

    /**
     * Передаёт все созданные пользователем коллекции другому аккаунту
     * и удаляет исходный аккаунт в одной транзакции.
     */
    public void deleteAccountTransfer(long currentUserId, String currentPassword,
                                      long newOwnerId) throws SQLException {
        if (currentUserId == newOwnerId) {
            throw new IllegalArgumentException("Нужно выбрать другой аккаунт.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String oldHash;
                String oldSalt;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT password_hash,password_salt FROM users WHERE id=?")) {
                    p.setLong(1, currentUserId);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) throw new IllegalArgumentException("Текущий аккаунт не найден.");
                        oldHash = r.getString("password_hash");
                        oldSalt = r.getString("password_salt");
                    }
                }

                if (oldHash == null || oldSalt == null
                        || !PasswordUtil.matches(currentPassword, oldSalt, oldHash)) {
                    throw new SecurityException("Неверный пароль текущего аккаунта.");
                }

                try (PreparedStatement p = c.prepareStatement(
                        "SELECT 1 FROM users WHERE id=?")) {
                    p.setLong(1, newOwnerId);
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next()) throw new IllegalArgumentException("Аккаунт нового владельца не найден.");
                    }
                }

                // Передача владения всеми коллекциями исходного пользователя.
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE collections SET creator_id=? WHERE creator_id=?")) {
                    p.setLong(1, newOwnerId);
                    p.setLong(2, currentUserId);
                    p.executeUpdate();
                }

                // Удаляем права старого аккаунта на чужие коллекции,
                // чтобы внешний ключ не мешал удалению пользователя.
                try (PreparedStatement p = c.prepareStatement(
                        "DELETE FROM collection_access WHERE user_id=?")) {
                    p.setLong(1, currentUserId);
                    p.executeUpdate();
                }

                try (PreparedStatement p = c.prepareStatement(
                        "DELETE FROM users WHERE id=?")) {
                    p.setLong(1, currentUserId);
                    if (p.executeUpdate() != 1) {
                        throw new SQLException("Не удалось удалить аккаунт.");
                    }
                }

                c.commit();
            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof SQLException) throw (SQLException) ex;
                if (ex instanceof RuntimeException) throw (RuntimeException) ex;
                throw new SQLException("Ошибка удаления аккаунта.", ex);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public boolean accountNeedsPassword(String login) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT password_hash,password_salt FROM users WHERE login=?")) {
            p.setString(1, login.trim());
            try (ResultSet r = p.executeQuery()) {
                return r.next() && (r.getString(1) == null || r.getString(2) == null);
            }
        }
    }

    /** Однократная установка пароля для аккаунта, созданного старой версией приложения. */
    public User setLegacyAccountPassword(String login, String password) throws SQLException {
        String clean = login.trim();
        validateAccount(clean, password);
        String salt = PasswordUtil.salt();
        String hash = PasswordUtil.hash(password, salt);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE users SET password_hash=?,password_salt=? " +
                             "WHERE login=? AND password_hash IS NULL")) {
            p.setString(1, hash);
            p.setString(2, salt);
            p.setString(3, clean);
            if (p.executeUpdate() == 1) {
                try (PreparedStatement q = c.prepareStatement("SELECT id,login FROM users WHERE login=?")) {
                    q.setString(1, clean);
                    try (ResultSet r = q.executeQuery()) {
                        if (r.next()) return new User(r.getLong(1), r.getString(2));
                    }
                }
            }
        }
        return null;
    }

    private void validateAccount(String login, String password) {
        if (login.isEmpty()) throw new IllegalArgumentException("Логин не может быть пустым.");
        if (password == null || password.length() < 4)
            throw new IllegalArgumentException("Пароль должен содержать минимум 4 символа.");
    }

    public List<GroupCollection> collections() throws SQLException {
        List<GroupCollection> out = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id,name,creator_id,password_version FROM collections ORDER BY name")) {
            while (r.next()) out.add(new GroupCollection(r.getLong(1), r.getString(2), r.getLong(3), r.getInt(4)));
        }
        return out;
    }

    public GroupCollection createCollection(String name, User user, String password) throws SQLException {
        if (user == null || user.isGuest()) throw new IllegalStateException("Для создания таблицы нужно войти в аккаунт");
        if (name.trim().isEmpty() || password == null || password.length() < 4)
            throw new IllegalArgumentException("Название обязательно, пароль таблицы — минимум 4 символа");
        String salt = PasswordUtil.salt();
        String hash = PasswordUtil.hash(password, salt);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "INSERT INTO collections(name,creator_id,password_hash,password_salt) VALUES(?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, name.trim()); p.setLong(2, user.getId());
            p.setString(3, hash); p.setString(4, salt); p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                return new GroupCollection(r.next() ? r.getLong(1) : 0, name.trim(), user.getId(), 1);
            }
        }
    }

    public boolean hasAccess(GroupCollection col, User user) throws SQLException {
        if (user == null || user.isGuest()) return false;
        if (col.getCreatorId() == user.getId()) return true;
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT 1 FROM collection_access WHERE user_id=? AND collection_id=? AND password_version=?")) {
            p.setLong(1, user.getId()); p.setLong(2, col.getId()); p.setInt(3, col.getPasswordVersion());
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        }
    }

    public boolean grantAccess(GroupCollection col, User user, String password) throws SQLException {
        if (user == null || user.isGuest()) return false;
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT password_hash,password_salt FROM collections WHERE id=?")) {
            p.setLong(1, col.getId());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next() || !PasswordUtil.matches(password, r.getString(2), r.getString(1))) return false;
            }
        }
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "INSERT OR REPLACE INTO collection_access(user_id,collection_id,password_version) VALUES(?,?,?)")) {
            p.setLong(1, user.getId()); p.setLong(2, col.getId()); p.setInt(3, col.getPasswordVersion());
            p.executeUpdate(); return true;
        }
    }

    public void deleteCollection(GroupCollection col, User user) throws SQLException {
        if (col == null || user == null || user.isGuest() || col.getCreatorId() != user.getId())
            throw new SecurityException("Удалить таблицу может только её создатель.");
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement("DELETE FROM collections WHERE id=? AND creator_id=?")) {
            p.setLong(1, col.getId()); p.setLong(2, user.getId());
            if (p.executeUpdate() != 1) throw new SQLException("Таблица не найдена или уже удалена.");
        }
    }

    public List<MusicGroup> groups(long collectionId) throws SQLException {
        List<MusicGroup> out = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT id,name,rating,hit,year,leader FROM music_groups WHERE collection_id=? ORDER BY rating DESC,name")) {
            p.setLong(1, collectionId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    MusicGroup group = new MusicGroup(r.getLong("id"), r.getString("name"),
                            r.getInt("rating"), r.getString("hit"), r.getInt("year"), r.getString("leader"));
                    loadGroupDetails(c, group);
                    out.add(group);
                }
            }
        }
        return out;
    }

    private void loadGroupDetails(Connection c, MusicGroup group) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "SELECT full_name,birth_date,role FROM members WHERE group_id=? ORDER BY id")) {
            p.setLong(1, group.getId());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) group.getMembers().add(new GroupMember(
                        r.getString("full_name"), r.getString("birth_date"), r.getString("role")));
            }
        }
        try (PreparedStatement p = c.prepareStatement(
                "SELECT event_date,city,show_time FROM tours WHERE group_id=? ORDER BY id")) {
            p.setLong(1, group.getId());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) group.getTours().add(new TourEvent(
                        r.getString("event_date"), r.getString("city"), r.getString("show_time")));
            }
        }
        try (PreparedStatement p = c.prepareStatement(
                "SELECT pl.name,s.title FROM playlists pl LEFT JOIN songs s ON s.playlist_id=pl.id " +
                "WHERE pl.group_id=? ORDER BY pl.id,s.id")) {
            p.setLong(1, group.getId());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    String title = r.getString("title");
                    if (title != null) group.getRepertoire().add(new Song(title, r.getString("name")));
                }
            }
        }
    }

    /** Saves the main list without deleting unchanged groups and their detail records. */
    public void saveGroups(long collectionId, List<MusicGroup> groups) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                Set<Long> retainedIds = new HashSet<>();
                for (MusicGroup g : groups) {
                    if (g.getName() == null || g.getName().isBlank()) continue;
                    if (g.getId() > 0) {
                        try (PreparedStatement update = c.prepareStatement(
                                "UPDATE music_groups SET name=?,rating=?,hit=?,year=?,leader=? WHERE id=? AND collection_id=?")) {
                            update.setString(1, g.getName().trim());
                            update.setInt(2, Math.max(1, Math.min(5, g.getRating())));
                            update.setString(3, g.getHit()); update.setInt(4, g.getYear());
                            update.setString(5, g.getLeader()); update.setLong(6, g.getId());
                            update.setLong(7, collectionId);
                            if (update.executeUpdate() == 1) retainedIds.add(g.getId());
                            else g.setId(insertGroup(c, collectionId, g));
                        }
                    } else {
                        g.setId(insertGroup(c, collectionId, g));
                    }
                }
                try (PreparedStatement q = c.prepareStatement("SELECT id FROM music_groups WHERE collection_id=?")) {
                    q.setLong(1, collectionId);
                    List<Long> toDelete = new ArrayList<>();
                    try (ResultSet r = q.executeQuery()) {
                        while (r.next()) {
                            long id = r.getLong(1);
                            boolean present = false;
                            for (MusicGroup g : groups) if (g.getId() == id) { present = true; break; }
                            if (!present) toDelete.add(id);
                        }
                    }
                    try (PreparedStatement del = c.prepareStatement("DELETE FROM music_groups WHERE id=? AND collection_id=?")) {
                        for (Long id : toDelete) { del.setLong(1, id); del.setLong(2, collectionId); del.addBatch(); }
                        del.executeBatch();
                    }
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof SQLException sql) throw sql;
                throw new SQLException("Не удалось сохранить список групп.", ex);
            } finally { c.setAutoCommit(true); }
        }
    }

    private long insertGroup(Connection c, long collectionId, MusicGroup g) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO music_groups(collection_id,name,rating,hit,year,leader) VALUES(?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            p.setLong(1, collectionId); p.setString(2, g.getName().trim());
            p.setInt(3, Math.max(1, Math.min(5, g.getRating()))); p.setString(4, g.getHit());
            p.setInt(5, g.getYear()); p.setString(6, g.getLeader()); p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
            if (r.next()) return r.getLong(1);
        }
        throw new SQLException("Не удалось получить ID новой группы.");
    }

    /** Saves members, tours and repertoire for one already-saved group. */
    public void saveGroupDetails(MusicGroup group) throws SQLException {
        if (group == null || group.getId() <= 0)
            throw new IllegalArgumentException("Сначала сохраните основную таблицу.");
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement("DELETE FROM members WHERE group_id=?")) {
                    p.setLong(1, group.getId()); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("DELETE FROM tours WHERE group_id=?")) {
                    p.setLong(1, group.getId()); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("DELETE FROM playlists WHERE group_id=?")) {
                    p.setLong(1, group.getId()); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO members(group_id,full_name,birth_date,role) VALUES(?,?,?,?)")) {
                    for (GroupMember m : group.getMembers()) {
                        if (m.getFullName() == null || m.getFullName().isBlank()) continue;
                        p.setLong(1, group.getId()); p.setString(2, m.getFullName());
                        p.setString(3, m.getBirthDate()); p.setString(4, m.getRole()); p.addBatch();
                    }
                    p.executeBatch();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO tours(group_id,event_date,city,show_time) VALUES(?,?,?,?)")) {
                    for (TourEvent t : group.getTours()) {
                        if ((t.getDate() == null || t.getDate().isBlank()) &&
                                (t.getCity() == null || t.getCity().isBlank())) continue;
                        p.setLong(1, group.getId()); p.setString(2, t.getDate());
                        p.setString(3, t.getCity()); p.setString(4, t.getShowTime()); p.addBatch();
                    }
                    p.executeBatch();
                }
                Map<String, Long> playlistIds = new LinkedHashMap<>();
                for (Song song : group.getRepertoire()) {
                    if (song.getTitle() == null || song.getTitle().isBlank()) continue;
                    String playlist = song.getPlaylist() == null || song.getPlaylist().isBlank()
                            ? "Без плейлиста" : song.getPlaylist().trim();
                    long playlistId = playlistIds.computeIfAbsent(playlist, name -> {
                        try (PreparedStatement p = c.prepareStatement(
                                "INSERT INTO playlists(group_id,name) VALUES(?,?)", Statement.RETURN_GENERATED_KEYS)) {
                            p.setLong(1, group.getId()); p.setString(2, name); p.executeUpdate();
                            try (ResultSet keys = p.getGeneratedKeys()) {
                                if (keys.next()) return keys.getLong(1);
                            }
                            try (Statement st = c.createStatement(); ResultSet r = st.executeQuery("SELECT last_insert_rowid()")) {
                                return r.next() ? r.getLong(1) : 0L;
                            }
                        } catch (SQLException ex) { throw new RuntimeException(ex); }
                    });
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO songs(playlist_id,title) VALUES(?,?)")) {
                        p.setLong(1, playlistId); p.setString(2, song.getTitle()); p.executeUpdate();
                    }
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof SQLException sql) throw sql;
                throw new SQLException("Не удалось сохранить подробности группы.", ex);
            } finally { c.setAutoCommit(true); }
        }
    }

}
