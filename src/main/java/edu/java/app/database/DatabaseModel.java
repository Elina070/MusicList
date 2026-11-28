package edu.java.app.database;

import edu.java.app.model.*;
import java.sql.*;
import java.util.*;

/** SQL operations used by the application. */
public class DatabaseModel {
    public List<User> users() throws SQLException {
        List<User> out=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection(); Statement s=c.createStatement(); ResultSet r=s.executeQuery("SELECT id,login FROM users ORDER BY login")){
            while(r.next()) out.add(new User(r.getLong(1),r.getString(2)));
        } return out;
    }
    public User findOrCreateUser(String login) throws SQLException {
        String clean=login.trim(); if(clean.isEmpty()) throw new IllegalArgumentException("Имя пользователя не может быть пустым");
        try(Connection c=DatabaseConnection.getConnection()){
            try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO users(login) VALUES(?)")){p.setString(1,clean);p.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("SELECT id,login FROM users WHERE login=?")){p.setString(1,clean);try(ResultSet r=p.executeQuery()){return new User(r.getLong(1),r.getString(2));}}
        }
    }
    public List<GroupCollection> collections() throws SQLException {
        List<GroupCollection> out=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id,name,creator_id,password_version FROM collections ORDER BY name")){
            while(r.next())out.add(new GroupCollection(r.getLong(1),r.getString(2),r.getLong(3),r.getInt(4)));
        }return out;
    }
    public GroupCollection createCollection(String name,User user,String password) throws SQLException {
        if(user==null||user.isGuest())throw new IllegalStateException("Для создания таблицы нужно войти в аккаунт");
        if(name.trim().isEmpty()||password.length()<4)throw new IllegalArgumentException("Название обязательно, пароль — минимум 4 символа");
        String salt=PasswordUtil.salt(),hash=PasswordUtil.hash(password,salt);
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO collections(name,creator_id,password_hash,password_salt) VALUES(?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            p.setString(1,name.trim());p.setLong(2,user.getId());p.setString(3,hash);p.setString(4,salt);p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys()){return new GroupCollection(r.next()?r.getLong(1):0,name.trim(),user.getId(),1);}
        }
    }
    public boolean hasAccess(GroupCollection col,User user) throws SQLException {
        if(user==null||user.isGuest())return false;
        if(col.getCreatorId()==user.getId())return true;
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT 1 FROM collection_access WHERE user_id=? AND collection_id=? AND password_version=?")){
            p.setLong(1,user.getId());p.setLong(2,col.getId());p.setInt(3,col.getPasswordVersion());try(ResultSet r=p.executeQuery()){return r.next();}
        }
    }
    public boolean grantAccess(GroupCollection col,User user,String password) throws SQLException {
        if(user==null||user.isGuest())return false;
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT password_hash,password_salt FROM collections WHERE id=?")){
            p.setLong(1,col.getId());try(ResultSet r=p.executeQuery()){
                if(!r.next()||!PasswordUtil.matches(password,r.getString(2),r.getString(1)))return false;
            }
        }
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("INSERT OR REPLACE INTO collection_access(user_id,collection_id,password_version) VALUES(?,?,?)")){
            p.setLong(1,user.getId());p.setLong(2,col.getId());p.setInt(3,col.getPasswordVersion());p.executeUpdate();return true;
        }
    }
    public void changePassword(GroupCollection col,String password) throws SQLException {
        String salt=PasswordUtil.salt(),hash=PasswordUtil.hash(password,salt);
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("UPDATE collections SET password_hash=?,password_salt=?,password_version=password_version+1 WHERE id=?")){
            p.setString(1,hash);p.setString(2,salt);p.setLong(3,col.getId());p.executeUpdate();
        }
    }
    public List<MusicGroup> groups(long collectionId) throws SQLException {
        List<MusicGroup> out=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT id,name,rating,hit,year,leader FROM music_groups WHERE collection_id=? ORDER BY rating DESC,name")){
            p.setLong(1,collectionId);try(ResultSet r=p.executeQuery()){while(r.next())out.add(new MusicGroup(r.getLong(1),r.getString(2),r.getInt(3),r.getString(4),r.getInt(5),r.getString(6)));}
        }return out;
    }
    public void saveGroups(long collectionId,List<MusicGroup> groups) throws SQLException {
        try(Connection c=DatabaseConnection.getConnection()){
            c.setAutoCommit(false);
            try(PreparedStatement del=c.prepareStatement("DELETE FROM music_groups WHERE collection_id=?")){del.setLong(1,collectionId);del.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO music_groups(collection_id,name,rating,hit,year,leader) VALUES(?,?,?,?,?,?)")){
                for(MusicGroup g:groups){if(g.getName()==null||g.getName().isBlank())continue;p.setLong(1,collectionId);p.setString(2,g.getName());p.setInt(3,Math.max(1,Math.min(5,g.getRating())));p.setString(4,g.getHit());p.setInt(5,g.getYear());p.setString(6,g.getLeader());p.addBatch();}p.executeBatch();
            } c.commit();
        }
    }
}
