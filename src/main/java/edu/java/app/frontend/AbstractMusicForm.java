package edu.java.app.frontend;

import javax.swing.*;
import java.awt.*;

/** Common base for the two application screens. */
public abstract class AbstractMusicForm extends JPanel {
    protected final JFrame window;
    protected AbstractMusicForm(JFrame window){this.window=window;setLayout(new BorderLayout(8,8));setBorder(BorderFactory.createEmptyBorder(10,12,10,12));}
    protected JButton button(String text){JButton b=new JButton(text);b.setFocusPainted(false);return b;}
}
