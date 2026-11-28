package edu.java.app.database;

import java.sql.SQLException;

/** Small facade that keeps SQL details out of the interface. */
public class DatabaseExecutor {
    private final DatabaseModel model = new DatabaseModel();
    public DatabaseModel getModel(){return model;}
    public void initialize() throws SQLException { DatabaseConnection.initialize(); }
}
