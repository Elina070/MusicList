package edu.java.app;

import edu.java.app.frontend.*;
import edu.java.app.database.*;
import edu.java.app.model.*;
import edu.java.app.reports.ReportGenerator;
import edu.java.app.files.TextFileManager;
import edu.java.app.files.XmlFileManager;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class MusicGroupList extends AbstractMusicForm {
    private final DatabaseController database;
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"№","Название группы","Рейтинг","Хит","Год основания","Лидер","Подробнее"},0){
        public boolean isCellEditable(int r,int c){return c>0&&c<6;}
        public Class<?> getColumnClass(int c){return c==0||c==2||c==4?Integer.class:Object.class;}
    };
    private final JTable table=new JTable(model);
    private User currentUser=new User(0,"Гость");
    private GroupCollection currentCollection;
    private final JLabel userLabel=new JLabel("Гость\nНет доступа к таблицам");
    private final JLabel roleLabel=new JLabel("Нет доступа к таблицам");
    private final JLabel collectionLabel=new JLabel("Таблица не выбрана");

    public MusicGroupList(JFrame window,DatabaseController database){super(window);this.database=database;build();}
    private void build(){
        JPanel top=new JPanel(new BorderLayout(12,4));
        JPanel account=new JPanel(new GridLayout(2,1));userLabel.setText("Пользователь: Гость");roleLabel.setText("Нет доступа к таблицам");account.add(userLabel);account.add(roleLabel);
        JButton login=button("Выбрать пользователя");login.addActionListener(e->chooseUser());
        JPanel userBox=new JPanel(new FlowLayout(FlowLayout.LEFT));userBox.add(account);userBox.add(login);
        JPanel collectionBox=new JPanel(new FlowLayout(FlowLayout.RIGHT));collectionBox.add(collectionLabel);JButton open=button("Выбрать таблицу");open.addActionListener(e->openCollection());collectionBox.add(open);
        top.add(userBox,BorderLayout.WEST);top.add(collectionBox,BorderLayout.EAST);
        JPanel header=new JPanel(new BorderLayout(4,4));header.add(top,BorderLayout.NORTH);header.add(new ToolbarFactory().create(this::toolbarAction,false),BorderLayout.SOUTH);add(header,BorderLayout.NORTH);
        table.setRowHeight(27);table.setAutoCreateRowSorter(true);table.getRowSorter().toggleSortOrder(2);table.getRowSorter().toggleSortOrder(2);table.getColumnModel().getColumn(6).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(6).setCellEditor(new ButtonEditor(new JCheckBox(),this::openDetails));
        add(new JScrollPane(table),BorderLayout.CENTER);
        model.addTableModelListener(e->{if(e.getType()==javax.swing.event.TableModelEvent.UPDATE){} });
        bindKeys();
    }
    private void bindKeys(){getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control S"),"save");getActionMap().put("save",new AbstractAction(){public void actionPerformed(ActionEvent e){save();}});
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control Z"),"undo");getActionMap().put("undo",new AbstractAction(){public void actionPerformed(ActionEvent e){JOptionPane.showMessageDialog(window,"Отмена будет доступна после фиксации истории изменений.");}});
    }
    private void chooseUser(){try{List<User> users=database.getModel().users();String[] options=new String[users.size()+1];options[0]="Новый пользователь…";for(int i=0;i<users.size();i++)options[i+1]=users.get(i).getLogin();Object choice=JOptionPane.showInputDialog(window,"Выберите аккаунт или создайте новый:","Пользователь",JOptionPane.QUESTION_MESSAGE,null,options,options[0]);if(choice==null)return;
        if(choice.equals(options[0])){String name=JOptionPane.showInputDialog(window,"Введите имя пользователя:");if(name==null||name.isBlank())return;currentUser=database.getModel().findOrCreateUser(name);}else{for(User u:users)if(u.getLogin().equals(choice))currentUser=u;}
        updateHeader();
    }catch(Exception ex){error(ex);}}
    private void openCollection(){if(currentUser.isGuest()){JOptionPane.showMessageDialog(window,"Сначала выберите пользователя.");return;}try{List<GroupCollection> all=database.getModel().collections();if(all.isEmpty()){JOptionPane.showMessageDialog(window,"Сохранённых таблиц пока нет. Создайте новую, заполнив пустую форму.");return;}String[] names=all.stream().map(GroupCollection::getName).toArray(String[]::new);String selected=(String)JOptionPane.showInputDialog(window,"Выберите таблицу:","Таблицы",JOptionPane.QUESTION_MESSAGE,null,names,names[0]);if(selected==null)return;GroupCollection col=all.stream().filter(c->c.getName().equals(selected)).findFirst().orElseThrow();
        if(!database.getModel().hasAccess(col,currentUser)){String password=JOptionPane.showInputDialog(window,"Введите пароль администратора:");if(password==null)return;if(!database.getModel().grantAccess(col,currentUser,password)){JOptionPane.showMessageDialog(window,"Неверный пароль.");return;}}
        currentCollection=col;loadGroups();updateHeader();
    }catch(Exception ex){error(ex);}}
    private void updateHeader(){userLabel.setText("Пользователь: "+currentUser.getLogin());String role=currentCollection==null?"Таблица не выбрана":currentCollection.getCreatorId()==currentUser.getId()?"Администратор таблицы":"Доступ к редактированию";roleLabel.setText(currentUser.isGuest()?"Нет доступа к таблицам":role);collectionLabel.setText(currentCollection==null?"Таблица не выбрана":"Таблица: "+currentCollection.getName());}
    private void loadGroups() throws Exception{model.setRowCount(0);for(MusicGroup g:database.getModel().groups(currentCollection.getId()))model.addRow(new Object[]{model.getRowCount()+1,g.getName(),g.getRating(),g.getHit(),g.getYear(),g.getLeader(),"Подробнее"});}
    private void save(){if(currentUser.isGuest()){JOptionPane.showMessageDialog(window,"Для сохранения выберите пользователя.");return;}try{if(currentCollection==null){String name=JOptionPane.showInputDialog(window,"Название новой таблицы:");if(name==null||name.isBlank())return;JPasswordField field=new JPasswordField();int result=JOptionPane.showConfirmDialog(window,field,"Пароль администратора (минимум 4 символа)",JOptionPane.OK_CANCEL_OPTION);if(result!=JOptionPane.OK_OPTION)return;currentCollection=database.getModel().createCollection(name,currentUser,new String(field.getPassword()));}
        database.getModel().saveGroups(currentCollection.getId(),readRows());updateHeader();JOptionPane.showMessageDialog(window,"Таблица сохранена.");
    }catch(Exception ex){error(ex);}}
    private java.util.List<MusicGroup> readRows(){java.util.List<MusicGroup> out=new ArrayList<>();for(int i=0;i<model.getRowCount();i++){try{String name=String.valueOf(model.getValueAt(i,1)).trim();if(name.isEmpty())continue;int rating=Integer.parseInt(String.valueOf(model.getValueAt(i,2)));int year=Integer.parseInt(String.valueOf(model.getValueAt(i,4)));if(rating<1||rating>5||year<1900||year>2026)throw new IllegalArgumentException("Проверьте рейтинг (1–5) и год (1900–2026)");out.add(new MusicGroup(0,name,rating,String.valueOf(model.getValueAt(i,3)),year,String.valueOf(model.getValueAt(i,5))));}catch(NumberFormatException e){throw new IllegalArgumentException("Рейтинг и год должны быть числами.");}}return out;}
    private void toolbarAction(String action){switch(action){case "save"->save();case "add"->{int at=table.getSelectedRow();model.insertRow(at<0?model.getRowCount():table.convertRowIndexToModel(at),new Object[]{model.getRowCount()+1,"",1,"",2000,"","Подробнее"});renumber();}case "delete"->{int[] rows=table.getSelectedRows();for(int i=rows.length-1;i>=0;i--)model.removeRow(table.convertRowIndexToModel(rows[i]));renumber();}case "find"->find();case "sort"->sort();case "top"->top();case "export"->exportReport();case "import"->importCsv();case "undo","redo"->JOptionPane.showMessageDialog(window,"История отмены/повтора будет подключена следующим этапом.");}}
    private void renumber(){for(int i=0;i<model.getRowCount();i++)model.setValueAt(i+1,i,0);}
    private void find(){String q=JOptionPane.showInputDialog(window,"Искать по всем столбцам:");if(q==null||q.isBlank())return;TableRowSorter<?> sorter=(TableRowSorter<?>)table.getRowSorter();sorter.setRowFilter(RowFilter.regexFilter("(?i)"+java.util.regex.Pattern.quote(q)));}
    private void sort(){String[] fields={"Название группы","Рейтинг","Хит","Год основания","Лидер"};Object v=JOptionPane.showInputDialog(window,"Сортировать по:","Сортировка",JOptionPane.QUESTION_MESSAGE,null,fields,fields[1]);if(v==null)return;int col=java.util.Arrays.asList(fields).indexOf(v)+1;table.getRowSorter().toggleSortOrder(col);}
    private void top(){String[] opts={"3","5","10","Показать все"};Object v=JOptionPane.showInputDialog(window,"Количество групп:","Top-N",JOptionPane.QUESTION_MESSAGE,null,opts,opts[0]);if(v==null)return;final int limit="Показать все".equals(v)?Integer.MAX_VALUE:Integer.parseInt(v.toString());TableRowSorter<?> s=(TableRowSorter<?>)table.getRowSorter();s.setRowFilter(limit==Integer.MAX_VALUE?null:new RowFilter<TableModel,Integer>(){public boolean include(Entry<? extends TableModel,? extends Integer> e){return e.getIdentifier()<limit;}});}
    private void exportReport(){String[] choices={"HTML-отчёт","TXT","XML"};Object choice=JOptionPane.showInputDialog(window,"Формат экспорта:","Экспорт",JOptionPane.QUESTION_MESSAGE,null,choices,choices[0]);if(choice==null)return;try{if(choice.equals(choices[0])){Path path=ReportGenerator.createHtml(currentCollection==null?"Новая таблица":currentCollection.getName(),readRows());Desktop.getDesktop().browse(path.toUri());}else{JFileChooser chooser=new JFileChooser();if(chooser.showSaveDialog(window)!=JFileChooser.APPROVE_OPTION)return;Path path=chooser.getSelectedFile().toPath();if(choice.equals("TXT"))TextFileManager.export(path,readRows());else XmlFileManager.export(path,readRows());}}catch(Exception ex){error(ex);}}
    private void importCsv(){JFileChooser chooser=new JFileChooser();if(chooser.showOpenDialog(window)!=JFileChooser.APPROVE_OPTION)return;try{Path path=chooser.getSelectedFile().toPath();List<MusicGroup> imported=path.toString().toLowerCase().endsWith(".xml")?XmlFileManager.read(path):TextFileManager.read(path);Object[] modes={"Добавить к существующим","Заменить всё"};int mode=JOptionPane.showOptionDialog(window,"Как импортировать данные?","Импорт",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,modes,modes[0]);if(mode==1)model.setRowCount(0);for(MusicGroup g:imported)model.addRow(new Object[]{model.getRowCount()+1,g.getName(),g.getRating(),g.getHit(),g.getYear(),g.getLeader(),"Подробнее"});renumber();}catch(Exception ex){error(ex);}}
    private void openDetails(int viewRow){int row=table.convertRowIndexToModel(viewRow);String name=String.valueOf(model.getValueAt(row,1));window.setContentPane(new GroupDetailsForm(window,name,()->{window.setContentPane(this);window.revalidate();window.repaint();}));window.revalidate();window.repaint();}
    private void error(Exception ex){JOptionPane.showMessageDialog(window,ex.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE);}
    private static class ButtonRenderer extends JButton implements TableCellRenderer{ButtonRenderer(){setText("Подробнее");}public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){return this;}}
    private static class ButtonEditor extends DefaultCellEditor{private final JButton button=new JButton("Подробнее");private int row;ButtonEditor(JCheckBox c,java.util.function.IntConsumer action){super(c);button.addActionListener(e->{fireEditingStopped();action.accept(row);});}public Component getTableCellEditorComponent(JTable t,Object v,boolean s,int r,int c){row=r;return button;}public Object getCellEditorValue(){return "Подробнее";}}
}
