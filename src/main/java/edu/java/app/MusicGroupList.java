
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
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class MusicGroupList extends AbstractMusicForm {

    private final DatabaseController database;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{
                    "№", "Название группы", "Рейтинг", "Хит",
                    "Год основания", "Лидер", "Подробнее", "_data"
            }, 0
    ) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return c >= 1 && c <= 6;
        }

        @Override
        public Class<?> getColumnClass(int c) {
            return c == 0 || c == 2 || c == 4
                    ? Integer.class
                    : Object.class;
        }
    };

    private final JTable table = new JTable(model);

    private User currentUser = new User(0, "Гость");
    private GroupCollection currentCollection;

    private final JLabel userLabel = new JLabel("Гость");
    private final JLabel roleLabel =
            new JLabel("Нет доступа к таблицам");
    private final JLabel collectionLabel =
            new JLabel("Таблица не выбрана");

    private JButton deleteCollectionButton;
    private JButton accountSettingsButton;

    public MusicGroupList(JFrame window, DatabaseController database) {
        super(window);
        this.database = database;
        build();
    }

    // =====================================================
    // ПОСТРОЕНИЕ ИНТЕРФЕЙСА
    // =====================================================

    private void build() {

        JPanel top = new JPanel(new BorderLayout(12, 4));

        JPanel account = new JPanel(new GridLayout(2, 1));

        userLabel.setText("Пользователь: Гость");
        roleLabel.setText("Нет доступа к таблицам");

        account.add(userLabel);
        account.add(roleLabel);

        JButton login = button("Выбрать пользователя");
        login.addActionListener(e -> chooseUser());

        JPanel userBox = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );

        userBox.add(account);
        userBox.add(login);

        accountSettingsButton = button("Управление аккаунтом");
        accountSettingsButton.setEnabled(false);
        accountSettingsButton.addActionListener(e -> openAccountSettings());
        userBox.add(accountSettingsButton);

        JPanel collectionBox = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        collectionBox.add(collectionLabel);

        JButton create = button("Создать новую таблицу");
        create.addActionListener(e -> createNewCollection());
        collectionBox.add(create);

        JButton open = button("Выбрать таблицу");
        open.addActionListener(e -> openCollection());
        collectionBox.add(open);

        deleteCollectionButton = button("Удалить таблицу");
        deleteCollectionButton.setEnabled(false);
        deleteCollectionButton.addActionListener(
                e -> deleteCurrentCollection()
        );

        collectionBox.add(deleteCollectionButton);

        top.add(userBox, BorderLayout.WEST);
        top.add(collectionBox, BorderLayout.EAST);

        JPanel header = new JPanel(new BorderLayout(4, 4));

        header.add(top, BorderLayout.NORTH);

        header.add(
                new ToolbarFactory().create(this::toolbarAction, false),
                BorderLayout.SOUTH
        );

        add(header, BorderLayout.NORTH);

        table.setRowHeight(27);
        table.setAutoCreateRowSorter(true);

        table.getRowSorter().toggleSortOrder(2);
        table.getRowSorter().toggleSortOrder(2);

        // Скрытая колонка хранит объект MusicGroup.
        table.removeColumn(table.getColumnModel().getColumn(7));

        table.getColumnModel()
                .getColumn(6)
                .setCellRenderer(new ButtonRenderer());

        table.getColumnModel()
                .getColumn(6)
                .setCellEditor(
                        new ButtonEditor(
                                new JCheckBox(),
                                this::openDetails
                        )
                );

        add(new JScrollPane(table), BorderLayout.CENTER);

        bindKeys();
    }

    private void bindKeys() {

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke("control S"), "save");

        getActionMap().put("save", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                save();
            }
        });

        // Ctrl+Z пока убран: полноценная история изменений
        // в проекте ещё не реализована.
    }

    // =====================================================
    // ВЫБОР ПОЛЬЗОВАТЕЛЯ
    // =====================================================

    private void chooseUser() {

        try {

            List<User> users = database.getModel().users();

            String[] options = new String[users.size() + 1];
            options[0] = "Создать новый аккаунт…";

            for (int i = 0; i < users.size(); i++) {
                options[i + 1] = users.get(i).getLogin();
            }

            Object choice = JOptionPane.showInputDialog(
                    window,
                    "Создать аккаунт или войти:",
                    "Аккаунт",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (choice == null) {
                return;
            }

            if (choice.equals(options[0])) {

                JTextField loginField = new JTextField();
                JPasswordField passwordField = new JPasswordField();
                JPasswordField confirmField = new JPasswordField();

                JPanel panel = new JPanel(
                        new GridLayout(0, 1, 4, 4)
                );

                panel.add(new JLabel("Логин:"));
                panel.add(loginField);

                panel.add(new JLabel("Пароль (минимум 4 символа):"));
                panel.add(passwordField);

                panel.add(new JLabel("Повторите пароль:"));
                panel.add(confirmField);

                int result = JOptionPane.showConfirmDialog(
                        window,
                        panel,
                        "Новый аккаунт",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE
                );

                if (result != JOptionPane.OK_OPTION) {
                    return;
                }

                String password =
                        new String(passwordField.getPassword());

                String confirmation =
                        new String(confirmField.getPassword());

                if (!password.equals(confirmation)) {
                    JOptionPane.showMessageDialog(
                            window,
                            "Пароли не совпадают."
                    );
                    return;
                }

                currentUser = database.getModel().registerUser(
                        loginField.getText(),
                        password
                );

            } else {

                String login = choice.toString();
                JPasswordField passwordField = new JPasswordField();

                if (database.getModel().accountNeedsPassword(login)) {

                    int result = JOptionPane.showConfirmDialog(
                            window,
                            new Object[]{
                                    "Этот аккаунт создан старой версией программы. " +
                                            "Задайте для него новый пароль:",
                                    passwordField
                            },
                            "Установка пароля",
                            JOptionPane.OK_CANCEL_OPTION
                    );

                    if (result != JOptionPane.OK_OPTION) {
                        return;
                    }

                    currentUser =
                            database.getModel().setLegacyAccountPassword(
                                    login,
                                    new String(passwordField.getPassword())
                            );

                    if (currentUser == null) {
                        throw new IllegalStateException(
                                "Не удалось установить пароль аккаунта."
                        );
                    }

                } else {

                    int result = JOptionPane.showConfirmDialog(
                            window,
                            new Object[]{
                                    "Пароль для аккаунта «" + login + "»:",
                                    passwordField
                            },
                            "Вход",
                            JOptionPane.OK_CANCEL_OPTION
                    );

                    if (result != JOptionPane.OK_OPTION) {
                        return;
                    }

                    currentUser = database.getModel().authenticateUser(
                            login,
                            new String(passwordField.getPassword())
                    );

                    if (currentUser == null) {
                        JOptionPane.showMessageDialog(
                                window,
                                "Неверный пароль.",
                                "Ошибка входа",
                                JOptionPane.ERROR_MESSAGE
                        );
                        return;
                    }
                }
            }

            currentCollection = null;
            model.setRowCount(0);

            updateHeader();

        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================
    // СОЗДАНИЕ НОВОЙ ТАБЛИЦЫ
    // =====================================================

    private void createNewCollection() {

        if (currentUser.isGuest()) {
            JOptionPane.showMessageDialog(
                    window,
                    "Сначала выберите пользователя."
            );
            return;
        }

        JTextField nameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JPasswordField confirmField = new JPasswordField();

        JPanel panel = new JPanel(
                new GridLayout(0, 1, 5, 5)
        );

        panel.add(new JLabel("Название новой таблицы:"));
        panel.add(nameField);

        panel.add(new JLabel("Пароль таблицы:"));
        panel.add(passwordField);

        panel.add(new JLabel("Повторите пароль:"));
        panel.add(confirmField);

        int result = JOptionPane.showConfirmDialog(
                window,
                panel,
                "Создание таблицы",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().trim();
        String password =
                new String(passwordField.getPassword());
        String confirmation =
                new String(confirmField.getPassword());

        if (name.isBlank()) {
            JOptionPane.showMessageDialog(
                    window,
                    "Введите название таблицы."
            );
            return;
        }

        if (password.length() < 4) {
            JOptionPane.showMessageDialog(
                    window,
                    "Пароль должен содержать минимум 4 символа."
            );
            return;
        }

        if (!password.equals(confirmation)) {
            JOptionPane.showMessageDialog(
                    window,
                    "Пароли не совпадают."
            );
            return;
        }

        try {

            currentCollection = database.getModel().createCollection(
                    name,
                    currentUser,
                    password
            );

            model.setRowCount(0);
            updateHeader();

            JOptionPane.showMessageDialog(
                    window,
                    "Таблица «" + name + "» создана."
            );

        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================
    // ВЫБОР СУЩЕСТВУЮЩЕЙ ТАБЛИЦЫ
    // =====================================================

    private void openCollection() {

        if (currentUser.isGuest()) {
            JOptionPane.showMessageDialog(
                    window,
                    "Сначала выберите пользователя."
            );
            return;
        }

        try {

            List<GroupCollection> all =
                    database.getModel().collections();

            if (all.isEmpty()) {
                JOptionPane.showMessageDialog(
                        window,
                        "Сохранённых таблиц пока нет. Создайте новую."
                );
                return;
            }

            String[] names = all.stream()
                    .map(GroupCollection::getName)
                    .toArray(String[]::new);

            String selected = (String) JOptionPane.showInputDialog(
                    window,
                    "Выберите таблицу:",
                    "Таблицы",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    names,
                    names[0]
            );

            if (selected == null) {
                return;
            }

            GroupCollection col = all.stream()
                    .filter(c -> c.getName().equals(selected))
                    .findFirst()
                    .orElseThrow();

            if (!database.getModel().hasAccess(col, currentUser)) {

                JPasswordField passwordField = new JPasswordField();

                int result = JOptionPane.showConfirmDialog(
                        window,
                        new Object[]{
                                "Введите пароль таблицы:",
                                passwordField
                        },
                        "Доступ к таблице",
                        JOptionPane.OK_CANCEL_OPTION
                );

                if (result != JOptionPane.OK_OPTION) {
                    return;
                }

                String password =
                        new String(passwordField.getPassword());

                if (!database.getModel().grantAccess(
                        col,
                        currentUser,
                        password
                )) {
                    JOptionPane.showMessageDialog(
                            window,
                            "Неверный пароль."
                    );
                    return;
                }
            }

            currentCollection = col;

            loadGroups();
            updateHeader();

        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================
    // УПРАВЛЕНИЕ АККАУНТОМ
    // =====================================================

    private void openAccountSettings() {
        if (currentUser == null || currentUser.isGuest()) {
            return;
        }

        AccountSettingsDialog dialog = new AccountSettingsDialog(
                window,
                database.getModel(),
                currentUser,
                () -> {
                    currentUser = new User(0, "Гость");
                    currentCollection = null;
                    model.setRowCount(0);
                    updateHeader();
                }
        );
        dialog.setVisible(true);
    }

    // =====================================================
    // ОБНОВЛЕНИЕ ШАПКИ
    // =====================================================

    private void updateHeader() {

        userLabel.setText(
                "Пользователь: " + currentUser.getLogin()
        );

        String role = currentCollection == null
                ? "Таблица не выбрана"
                : currentCollection.getCreatorId() == currentUser.getId()
                    ? "Администратор таблицы"
                    : "Доступ к редактированию";

        roleLabel.setText(
                currentUser.isGuest()
                        ? "Нет доступа к таблицам"
                        : role
        );

        collectionLabel.setText(
                currentCollection == null
                        ? "Таблица не выбрана"
                        : "Таблица: " + currentCollection.getName()
        );

        if (accountSettingsButton != null) {
            accountSettingsButton.setEnabled(
                    currentUser != null && !currentUser.isGuest()
            );
        }

        if (deleteCollectionButton != null) {
            deleteCollectionButton.setEnabled(
                    currentCollection != null
                            && !currentUser.isGuest()
                            && currentCollection.getCreatorId()
                            == currentUser.getId()
            );
        }
    }

    // =====================================================
    // УДАЛЕНИЕ ТАБЛИЦЫ
    // =====================================================

    private void deleteCurrentCollection() {

        if (currentCollection == null
                || currentUser.isGuest()
                || currentCollection.getCreatorId() != currentUser.getId()) {

            JOptionPane.showMessageDialog(
                    window,
                    "Удалить таблицу может только её создатель."
            );
            return;
        }

        int answer = JOptionPane.showConfirmDialog(
                window,
                "Удалить таблицу «" + currentCollection.getName() +
                        "» целиком?\nБудут удалены все группы и связанные подробные данные.",
                "Удаление таблицы",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            database.getModel().deleteCollection(
                    currentCollection,
                    currentUser
            );

            currentCollection = null;
            model.setRowCount(0);

            updateHeader();

            JOptionPane.showMessageDialog(
                    window,
                    "Таблица полностью удалена."
            );

        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================
    // ЗАГРУЗКА ГРУПП И ИХ ПОДРОБНОСТЕЙ
    // =====================================================

    private void loadGroups() throws Exception {

        model.setRowCount(0);

        for (MusicGroup g : database.getModel().groups(
                currentCollection.getId()
        )) {

            model.addRow(new Object[]{
                    model.getRowCount() + 1,
                    g.getName(),
                    g.getRating(),
                    g.getHit(),
                    g.getYear(),
                    g.getLeader(),
                    "Подробнее",
                    g
            });
        }
    }

    // =====================================================
    // СОХРАНЕНИЕ ВСЕЙ ТАБЛИЦЫ
    // =====================================================

    private void save() {

        if (table.isEditing()) {
            TableCellEditor editor = table.getCellEditor();

            if (editor != null && !editor.stopCellEditing()) {
                return;
            }
        }

        if (currentUser.isGuest()) {
            JOptionPane.showMessageDialog(
                    window,
                    "Для сохранения выберите пользователя."
            );
            return;
        }

        try {

            if (currentCollection == null) {
                JOptionPane.showMessageDialog(
                        window,
                        "Сначала создайте новую таблицу или выберите существующую."
                );
                return;
            }

            List<MusicGroup> rows = readRows();

            // Сначала сохраняем основные записи.
            // Для новых групп DatabaseModel присвоит ID объектам.
            database.getModel().saveGroups(
                    currentCollection.getId(),
                    rows
            );

            // Затем автоматически сохраняем подробности ВСЕХ групп.
            saveAllGroupDetails(rows);

            updateHeader();

            JOptionPane.showMessageDialog(
                    window,
                    "Таблица и все подробности успешно сохранены.\n" +
                            "Количество групп: " + rows.size()
            );

        } catch (Exception ex) {
            error(ex);
        }
    }

    /**
     * Сохраняет участников, туры и репертуар каждой группы.
     * Вызывается после saveGroups(), когда у новых групп уже есть ID.
     */
    private void saveAllGroupDetails(List<MusicGroup> groups)
            throws Exception {

        for (MusicGroup group : groups) {

            if (group.getId() <= 0) {
                throw new IllegalStateException(
                        "У группы «" + group.getName() +
                                "» отсутствует ID в базе данных."
                );
            }

            database.getModel().saveGroupDetails(group);
        }
    }

    // =====================================================
    // ЧТЕНИЕ СТРОК ОСНОВНОЙ ТАБЛИЦЫ
    // =====================================================

    private List<MusicGroup> readRows() {

        List<MusicGroup> out = new ArrayList<>();

        for (int i = 0; i < model.getRowCount(); i++) {

            try {

                String name = String.valueOf(
                        model.getValueAt(i, 1)
                ).trim();

                if (name.isEmpty()) {
                    continue;
                }

                int rating = Integer.parseInt(
                        String.valueOf(model.getValueAt(i, 2)).trim()
                );

                int year = Integer.parseInt(
                        String.valueOf(model.getValueAt(i, 4)).trim()
                );

                if (rating < 1 || rating > 5
                        || year < 1900 || year > 2026) {

                    throw new IllegalArgumentException(
                            "Проверьте рейтинг (1–5) и год основания (1900–2026)."
                    );
                }

                // Берём существующий объект, чтобы не потерять
                // его ID, участников, туры и репертуар.
                MusicGroup group =
                        (MusicGroup) model.getValueAt(i, 7);

                if (group == null) {
                    group = new MusicGroup(
                            0,
                            name,
                            rating,
                            "",
                            year,
                            ""
                    );
                }

                // Меняем только основные поля.
                group.setName(name);
                group.setRating(rating);
                group.setHit(String.valueOf(model.getValueAt(i, 3)));
                group.setYear(year);
                group.setLeader(String.valueOf(model.getValueAt(i, 5)));

                // Сохраняем тот же объект в скрытой колонке.
                model.setValueAt(group, i, 7);

                out.add(group);

            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Рейтинг и год должны быть числами."
                );
            }
        }

        return out;
    }

    // =====================================================
    // ДЕЙСТВИЯ ПАНЕЛИ ИНСТРУМЕНТОВ
    // =====================================================

    private void toolbarAction(String action) {

        switch (action) {

            case "save" -> save();

            case "add" -> {

                int at = table.getSelectedRow();

                model.insertRow(
                        at < 0
                                ? model.getRowCount()
                                : table.convertRowIndexToModel(at),
                        new Object[]{
                                model.getRowCount() + 1,
                                "",
                                1,
                                "",
                                2000,
                                "",
                                "Подробнее",
                                new MusicGroup(0, "", 1, "", 2000, "")
                        }
                );

                renumber();
            }

            case "delete" -> {

                int[] rows = table.getSelectedRows();

                for (int i = rows.length - 1; i >= 0; i--) {
                    model.removeRow(
                            table.convertRowIndexToModel(rows[i])
                    );
                }

                renumber();
            }

            case "find" -> find();
            case "sort" -> sort();
            case "top" -> top();
            case "export" -> exportReport();
            case "import" -> importCsv();

            // Undo/redo отключены, пока история изменений не реализована.
        }
    }

    private void renumber() {

        for (int i = 0; i < model.getRowCount(); i++) {
            model.setValueAt(i + 1, i, 0);
        }
    }

    // =====================================================
    // ПОИСК
    // =====================================================

    private void find() {

        String q = JOptionPane.showInputDialog(
                window,
                "Введите текст для поиска.\nОставьте поле пустым, чтобы сбросить фильтр:"
        );

        if (q == null) {
            return;
        }

        TableRowSorter<?> sorter =
                (TableRowSorter<?>) table.getRowSorter();

        if (q.isBlank()) {
            sorter.setRowFilter(null);
            return;
        }

        sorter.setRowFilter(
                RowFilter.regexFilter(
                        "(?i)" + java.util.regex.Pattern.quote(q)
                )
        );
    }

    // =====================================================
    // СОРТИРОВКА
    // =====================================================

    private void sort() {

        String[] fields = {
                "Название группы",
                "Рейтинг",
                "Хит",
                "Год основания",
                "Лидер"
        };

        Object v = JOptionPane.showInputDialog(
                window,
                "Сортировать по:",
                "Сортировка",
                JOptionPane.QUESTION_MESSAGE,
                null,
                fields,
                fields[1]
        );

        if (v == null) {
            return;
        }

        int col = java.util.Arrays.asList(fields).indexOf(v) + 1;

        table.getRowSorter().toggleSortOrder(col);
    }

    // =====================================================
    // TOP-N
    // =====================================================

    private void top() {

        String[] opts = {
                "3", "5", "10", "Показать все"
        };

        Object v = JOptionPane.showInputDialog(
                window,
                "Количество групп:",
                "Top-N",
                JOptionPane.QUESTION_MESSAGE,
                null,
                opts,
                opts[0]
        );

        if (v == null) {
            return;
        }

        final int limit = "Показать все".equals(v)
                ? Integer.MAX_VALUE
                : Integer.parseInt(v.toString());

        TableRowSorter<?> sorter =
                (TableRowSorter<?>) table.getRowSorter();

        sorter.setRowFilter(
                limit == Integer.MAX_VALUE
                        ? null
                        : new RowFilter<TableModel, Integer>() {
                            @Override
                            public boolean include(
                                    Entry<? extends TableModel,
                                            ? extends Integer> entry
                            ) {
                                return entry.getIdentifier() < limit;
                            }
                        }
        );
    }

    // =====================================================
    // ЭКСПОРТ
    // =====================================================

    private void exportReport() {

        String[] choices = {
                "HTML-отчёт", "TXT", "XML"
        };

        Object choice = JOptionPane.showInputDialog(
                window,
                "Формат экспорта:",
                "Экспорт",
                JOptionPane.QUESTION_MESSAGE,
                null,
                choices,
                choices[0]
        );

        if (choice == null) {
            return;
        }

        try {

            if (choice.equals(choices[0])) {

                Path path = ReportGenerator.createHtml(
                        currentCollection == null
                                ? "Новая таблица"
                                : currentCollection.getName(),
                        readRows()
                );

                Desktop.getDesktop().browse(path.toUri());

            } else {

                JFileChooser chooser = new JFileChooser();

                if (chooser.showSaveDialog(window)
                        != JFileChooser.APPROVE_OPTION) {
                    return;
                }

                Path path = chooser.getSelectedFile().toPath();

                if (choice.equals("TXT")) {
                    TextFileManager.export(
                            path,
                            readGroupsForExport()
                    );
                } else {
                    XmlFileManager.export(
                            path,
                            readGroupsForExport()
                    );
                }
            }

        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================
    // ИМПОРТ
    // =====================================================

    private void importCsv() {

        if (currentUser.isGuest()) {
            JOptionPane.showMessageDialog(
                    window,
                    "Сначала выберите пользователя."
            );
            return;
        }

        if (currentCollection == null) {
            JOptionPane.showMessageDialog(
                    window,
                    "Сначала создайте новую таблицу или выберите существующую."
            );
            return;
        }

        JFileChooser chooser = new JFileChooser();

        if (chooser.showOpenDialog(window)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {

            Path path = chooser.getSelectedFile().toPath();

            List<MusicGroup> imported =
                    path.toString().toLowerCase().endsWith(".xml")
                            ? XmlFileManager.read(path)
                            : TextFileManager.read(path);

            Object[] modes = {
                    "Добавить к существующим",
                    "Заменить всё"
            };

            int mode = JOptionPane.showOptionDialog(
                    window,
                    "Как импортировать данные?",
                    "Импорт",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    modes,
                    modes[0]
            );

            if (mode < 0) {
                return;
            }

            if (mode == 1) {
                model.setRowCount(0);
            }

            for (MusicGroup g : imported) {

                model.addRow(new Object[]{
                        model.getRowCount() + 1,
                        g.getName(),
                        g.getRating(),
                        g.getHit(),
                        g.getYear(),
                        g.getLeader(),
                        "Подробнее",
                        g
                });
            }

            renumber();

            // После импорта автоматически сохраняем всю таблицу,
            // включая участников, туры и репертуар каждой группы.
            List<MusicGroup> allGroups = readRows();

            database.getModel().saveGroups(
                    currentCollection.getId(),
                    allGroups
            );

            saveAllGroupDetails(allGroups);

            updateHeader();

            JOptionPane.showMessageDialog(
                    window,
                    "Импорт завершён.\n" +
                            "Импортировано групп: " + imported.size() +
                            "\nВсего групп в таблице: " + allGroups.size() +
                            "\nОсновные данные и подробности сохранены в базе."
            );

        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================
    // ПОДГОТОВКА ДАННЫХ ДЛЯ ЭКСПОРТА
    // =====================================================

    private List<MusicGroup> readGroupsForExport() {

        List<MusicGroup> out = new ArrayList<>();

        for (int i = 0; i < model.getRowCount(); i++) {

            String name = String.valueOf(
                    model.getValueAt(i, 1)
            ).trim();

            if (name.isEmpty()) {
                continue;
            }

            MusicGroup group =
                    (MusicGroup) model.getValueAt(i, 7);

            if (group == null) {
                group = new MusicGroup(
                        0,
                        name,
                        1,
                        "",
                        2000,
                        ""
                );
            }

            group.setName(name);

            group.setRating(Integer.parseInt(
                    String.valueOf(model.getValueAt(i, 2))
            ));

            group.setHit(String.valueOf(model.getValueAt(i, 3)));

            group.setYear(Integer.parseInt(
                    String.valueOf(model.getValueAt(i, 4))
            ));

            group.setLeader(String.valueOf(model.getValueAt(i, 5)));

            out.add(group);
        }

        return out;
    }

    // =====================================================
    // ПОДРОБНОСТИ ГРУППЫ
    // =====================================================

    private void openDetails(int viewRow) {

        if (viewRow < 0 || viewRow >= table.getRowCount()) {
            return;
        }

        int row = table.convertRowIndexToModel(viewRow);

        MusicGroup group =
                (MusicGroup) model.getValueAt(row, 7);

        if (group == null) {

            group = new MusicGroup(
                    0,
                    String.valueOf(model.getValueAt(row, 1)),
                    1,
                    "",
                    2000,
                    ""
            );

            model.setValueAt(group, row, 7);
        }

        MusicGroup selectedGroup = group;

        window.setContentPane(
                new GroupDetailsForm(
                        window,
                        selectedGroup,
                        database,
                        () -> {
                            window.setContentPane(this);
                            window.revalidate();
                            window.repaint();
                        }
                )
        );

        window.revalidate();
        window.repaint();
    }

    // =====================================================
    // ОБРАБОТКА ОШИБОК
    // =====================================================

    private void error(Exception ex) {

        JOptionPane.showMessageDialog(
                window,
                ex.getMessage(),
                "Ошибка",
                JOptionPane.ERROR_MESSAGE
        );

        ex.printStackTrace();
    }

    // =====================================================
    // КНОПКА "ПОДРОБНЕЕ"
    // =====================================================

    private static class ButtonRenderer
            extends JButton implements TableCellRenderer {

        ButtonRenderer() {
            setText("Подробнее");
            setFocusPainted(false);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t,
                Object v,
                boolean s,
                boolean f,
                int r,
                int c
        ) {
            return this;
        }
    }

    private static class ButtonEditor extends DefaultCellEditor {

        private final JButton button = new JButton("Подробнее");

        private final java.util.function.IntConsumer action;

        private int row;

        ButtonEditor(
                JCheckBox checkBox,
                java.util.function.IntConsumer action
        ) {
            super(checkBox);

            this.action = action;

            button.setFocusPainted(false);

            button.addActionListener(e -> {
                fireEditingStopped();
                this.action.accept(row);
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable t,
                Object v,
                boolean s,
                int r,
                int c
        ) {
            row = r;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return "Подробнее";
        }
    }
}
