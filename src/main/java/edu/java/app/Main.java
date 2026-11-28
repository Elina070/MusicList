package edu.java.app;

import edu.java.app.database.DatabaseController;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseController db=new DatabaseController();db.initialize();
                JFrame frame=new JFrame("MusicList — Музыкальные группы");frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setSize(1120,680);frame.setLocationRelativeTo(null);
                frame.setContentPane(new MusicGroupList(frame,db));frame.setVisible(true);
            } catch(Exception e) { JOptionPane.showMessageDialog(null,"Не удалось запустить приложение: "+e.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE); }
        });
    }
}
