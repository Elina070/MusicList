package edu.java.app.model;

public class User {
    private final long id;
    private final String login;

    public User(long id, String login) { this.id = id; this.login = login; }
    public long getId() { return id; }
    public String getLogin() { return login; }
    public boolean isGuest() { return id == 0; }
    @Override public String toString() { return login; }
}
