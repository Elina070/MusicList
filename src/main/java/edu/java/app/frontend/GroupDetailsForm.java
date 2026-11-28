package edu.java.app.frontend;

import edu.java.app.frontend.tablemodels.*;
import javax.swing.*;
import java.awt.*;

public class GroupDetailsForm extends AbstractMusicForm {
    public GroupDetailsForm(JFrame window,String groupName,Runnable back){super(window);
        JPanel header=new JPanel(new BorderLayout());header.add(new JLabel("Карточка группы — "+groupName,SwingConstants.CENTER),BorderLayout.NORTH);header.add(new ToolbarFactory().create(action->{if(action.equals("add")){JOptionPane.showMessageDialog(window,"Выберите таблицу и добавьте строку в неё.");}else if(action.equals("save"))JOptionPane.showMessageDialog(window,"Изменения карточки будут сохраняться вместе с таблицей.");else if(action.equals("export"))JOptionPane.showMessageDialog(window,"Экспорт карточки будет доступен после подключения хранения подробных данных.");},true),BorderLayout.SOUTH);add(header,BorderLayout.NORTH);
        JPanel tables=new JPanel(new GridLayout(2,1,8,8));
        JTable members=new JTable(new MemberTableModel());JTable tours=new JTable(new TourTableModel());JTable repertoire=new JTable(new RepertoireTableModel());
        JPanel bottom=new JPanel(new GridLayout(1,2,8,8));bottom.add(new JScrollPane(tours));bottom.add(new JScrollPane(repertoire));
        tables.add(new JScrollPane(members));tables.add(bottom);add(tables,BorderLayout.CENTER);
        JButton backButton=button("НАЗАД");backButton.addActionListener(e->back.run());add(backButton,BorderLayout.SOUTH);
    }
}
