package edu.java.app.frontend;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class ToolbarFactory {
    public JToolBar create(Consumer<String> action, boolean detail){
        JToolBar bar=new JToolBar();bar.setFloatable(false);
        add(bar,"Сохранить","save",action);add(bar,"Экспорт","export",action);
        if(!detail)add(bar,"Импорт","import",action);
        add(bar,"Добавить","add",action);add(bar,"Удалить","delete",action);
        add(bar,"Найти","find",action);add(bar,"Сортировка","sort",action);
        add(bar,"Top-N","top",action);add(bar,"Отменить","undo",action);add(bar,"Повторить","redo",action);
        return bar;
    }
    private void add(JToolBar bar,String label,String command,Consumer<String> action){JButton b=new JButton(label);b.setActionCommand(command);b.addActionListener(e->action.accept(command));bar.add(b);}
}
