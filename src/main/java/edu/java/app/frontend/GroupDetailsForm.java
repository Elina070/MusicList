
package edu.java.app.frontend;

import edu.java.app.database.DatabaseController;
import edu.java.app.frontend.tablemodels.*;
import edu.java.app.model.*;
import edu.java.app.reports.ReportGenerator;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

public class GroupDetailsForm extends AbstractMusicForm {

    private final MusicGroup group;
    private final DatabaseController database;
    private final Runnable back;

    private final MemberTableModel memberModel =
            new MemberTableModel();

    private final TourTableModel tourModel =
            new TourTableModel();

    private final RepertoireTableModel repertoireModel =
            new RepertoireTableModel();

    private final JTable membersTable = new JTable(memberModel);
    private final JTable toursTable = new JTable(tourModel);
    private final JTable repertoireTable = new JTable(repertoireModel);

    public GroupDetailsForm(
            JFrame window,
            MusicGroup group,
            DatabaseController database,
            Runnable back
    ) {
        super(window);

        this.group = group;
        this.database = database;
        this.back = back;

        loadData();
        build();
    }

    // =====================================================
    // ЗАГРУЗКА ДАННЫХ
    // =====================================================

    private void loadData() {

        for (GroupMember member : group.getMembers()) {
            memberModel.addRow(
                    member.getFullName(),
                    member.getBirthDate(),
                    member.getRole()
            );
        }

        for (TourEvent tour : group.getTours()) {
            tourModel.addRow(
                    tour.getDate(),
                    tour.getCity(),
                    tour.getShowTime()
            );
        }

        for (Song song : group.getRepertoire()) {
            repertoireModel.addRow(
                    song.getTitle(),
                    song.getPlaylist()
            );
        }
    }

    // =====================================================
    // ПОСТРОЕНИЕ ОКНА
    // =====================================================

    private void build() {

        JLabel title = new JLabel(
                "Карточка группы — " + group.getName(),
                SwingConstants.CENTER
        );

        title.setFont(
                title.getFont().deriveFont(Font.BOLD, 18f)
        );

        JButton saveButton = button("Сохранить подробности");
        saveButton.addActionListener(e -> saveDetails());

        JButton reportButton = button("Создать отчёт");
        reportButton.addActionListener(e -> createReport());

        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.add(saveButton);
        actions.add(reportButton);

        JPanel header = new JPanel(new BorderLayout(5, 5));
        header.add(title, BorderLayout.NORTH);
        header.add(actions, BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);

        membersTable.setRowHeight(25);
        toursTable.setRowHeight(25);
        repertoireTable.setRowHeight(25);

        JPanel membersPanel = createTablePanel(
                "Участники",
                membersTable,
                memberModel
        );

        JPanel toursPanel = createTablePanel(
                "Концертные туры",
                toursTable,
                tourModel
        );

        JPanel repertoirePanel = createTablePanel(
                "Репертуар",
                repertoireTable,
                repertoireModel
        );

        JPanel bottom = new JPanel(
                new GridLayout(1, 2, 8, 8)
        );

        bottom.add(toursPanel);
        bottom.add(repertoirePanel);

        JPanel content = new JPanel(
                new GridLayout(2, 1, 8, 8)
        );

        content.add(membersPanel);
        content.add(bottom);

        add(content, BorderLayout.CENTER);

        JButton backButton = button("Назад");

        backButton.addActionListener(e -> {
            if (stopEditing()) {
                back.run();
            }
        });

        JPanel footer = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );

        footer.add(backButton);

        add(footer, BorderLayout.SOUTH);
    }

    // =====================================================
    // ПАНЕЛЬ ТАБЛИЦЫ
    // =====================================================

    private JPanel createTablePanel(
            String title,
            JTable table,
            AbstractGroupTableModel model
    ) {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        panel.setBorder(
                BorderFactory.createTitledBorder(title)
        );

        panel.add(
                new JScrollPane(table),
                BorderLayout.CENTER
        );

        JButton addButton = button("Добавить строку");

        addButton.addActionListener(e -> {

            model.addEmptyRow();

            int row = model.getRowCount() - 1;

            if (row >= 0) {
                table.setRowSelectionInterval(row, row);
                table.editCellAt(row, 0);
                table.requestFocusInWindow();
            }
        });

        JButton removeButton = button("Удалить строку");

        removeButton.addActionListener(e -> {

            int selected = table.getSelectedRow();

            if (selected < 0) {
                JOptionPane.showMessageDialog(
                        window,
                        "Сначала выберите строку."
                );
                return;
            }

            int modelRow = table.convertRowIndexToModel(selected);
            model.removeRow(modelRow);
        });

        JPanel controls = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );

        controls.add(addButton);
        controls.add(removeButton);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    // =====================================================
    // ЗАВЕРШЕНИЕ РЕДАКТИРОВАНИЯ
    // =====================================================

    private boolean stopEditing() {

        JTable[] tables = {
                membersTable,
                toursTable,
                repertoireTable
        };

        for (JTable table : tables) {

            if (table.isEditing()) {

                if (!table.getCellEditor().stopCellEditing()) {
                    return false;
                }
            }
        }

        return true;
    }

    // =====================================================
    // СОХРАНЕНИЕ ПОДРОБНОСТЕЙ
    // =====================================================

    private void saveDetails() {

        if (!stopEditing()) {
            return;
        }

        if (group.getId() <= 0) {
            JOptionPane.showMessageDialog(
                    window,
                    "Сначала сохраните основную таблицу групп.",
                    "Группа не сохранена",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {

            group.getMembers().clear();
            group.getTours().clear();
            group.getRepertoire().clear();

            // Участники
            for (int i = 0; i < memberModel.getRowCount(); i++) {

                String name = value(
                        memberModel.getValueAt(i, 0)
                );

                String birthDate = value(
                        memberModel.getValueAt(i, 1)
                );

                String role = value(
                        memberModel.getValueAt(i, 2)
                );

                if (!name.isBlank()) {
                    group.getMembers().add(
                            new GroupMember(name, birthDate, role)
                    );
                }
            }

            // Туры
            for (int i = 0; i < tourModel.getRowCount(); i++) {

                String date = value(
                        tourModel.getValueAt(i, 0)
                );

                String city = value(
                        tourModel.getValueAt(i, 1)
                );

                String showTime = value(
                        tourModel.getValueAt(i, 2)
                );

                if (!date.isBlank() || !city.isBlank()) {
                    group.getTours().add(
                            new TourEvent(date, city, showTime)
                    );
                }
            }

            // Репертуар
            for (int i = 0; i < repertoireModel.getRowCount(); i++) {

                String song = value(
                        repertoireModel.getValueAt(i, 0)
                );

                String playlist = value(
                        repertoireModel.getValueAt(i, 1)
                );

                if (!song.isBlank()) {
                    group.getRepertoire().add(
                            new Song(song, playlist)
                    );
                }
            }

            database.getModel().saveGroupDetails(group);

            JOptionPane.showMessageDialog(
                    window,
                    "Подробности группы «" +
                            group.getName() +
                            "» сохранены."
            );

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    window,
                    "Не удалось сохранить подробности:\n" +
                            ex.getMessage(),
                    "Ошибка сохранения",
                    JOptionPane.ERROR_MESSAGE
            );

            ex.printStackTrace();
        }
    }

    // =====================================================
    // СОЗДАНИЕ ОТЧЁТА ПО ГРУППЕ
    // =====================================================

    private void createReport() {

        if (!stopEditing()) {
            return;
        }

        try {

            // Сначала обновляем объект данными из текущих таблиц.
            group.getMembers().clear();
            group.getTours().clear();
            group.getRepertoire().clear();

            for (int i = 0; i < memberModel.getRowCount(); i++) {

                String name = value(memberModel.getValueAt(i, 0));
                String birthDate = value(memberModel.getValueAt(i, 1));
                String role = value(memberModel.getValueAt(i, 2));

                if (!name.isBlank()) {
                    group.getMembers().add(
                            new GroupMember(name, birthDate, role)
                    );
                }
            }

            for (int i = 0; i < tourModel.getRowCount(); i++) {

                String date = value(tourModel.getValueAt(i, 0));
                String city = value(tourModel.getValueAt(i, 1));
                String showTime = value(tourModel.getValueAt(i, 2));

                if (!date.isBlank() || !city.isBlank()) {
                    group.getTours().add(
                            new TourEvent(date, city, showTime)
                    );
                }
            }

            for (int i = 0; i < repertoireModel.getRowCount(); i++) {

                String song = value(repertoireModel.getValueAt(i, 0));
                String playlist = value(repertoireModel.getValueAt(i, 1));

                if (!song.isBlank()) {
                    group.getRepertoire().add(
                            new Song(song, playlist)
                    );
                }
            }

            Path report = ReportGenerator.createGroupDetailsHtml(group);

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(report.toUri());
            } else {
                JOptionPane.showMessageDialog(
                        window,
                        "Отчёт создан, но автоматическое открытие браузера недоступно:\n" +
                                report
                );
                return;
            }

            JOptionPane.showMessageDialog(
                    window,
                    "Отчёт по группе «" + group.getName() +
                            "» создан и открыт в браузере."
            );

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    window,
                    "Не удалось создать отчёт:\n" +
                            ex.getMessage(),
                    "Ошибка отчёта",
                    JOptionPane.ERROR_MESSAGE
            );

            ex.printStackTrace();
        }
    }

    private String value(Object object) {
        return object == null ? "" : object.toString().trim();
    }
}
