package edu.java.app.frontend;

import edu.java.app.database.DatabaseModel;
import edu.java.app.model.User;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Окно управления учётной записью MusicList.
 * Позволяет изменить пароль или удалить аккаунт с передачей созданных коллекций.
 */
public class AccountSettingsDialog extends JDialog {

    private final DatabaseModel database;
    private final User currentUser;
    private final Runnable afterDelete;

    public AccountSettingsDialog(Window owner, DatabaseModel database,
                                 User currentUser, Runnable afterDelete) {
        super(owner, "Управление аккаунтом", ModalityType.APPLICATION_MODAL);
        this.database = database;
        this.currentUser = currentUser;
        this.afterDelete = afterDelete;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JLabel heading = new JLabel(
                "Аккаунт: " + currentUser.getLogin(),
                SwingConstants.CENTER
        );
        heading.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        add(heading, BorderLayout.NORTH);

        JButton changePassword = new JButton("Сменить пароль");
        changePassword.addActionListener(e -> changePassword());

        JButton deleteAccount = new JButton("Удалить аккаунт");
        deleteAccount.addActionListener(e -> deleteAccount());

        JButton close = new JButton("Закрыть");
        close.addActionListener(e -> dispose());

        JPanel actions = new JPanel(new GridLayout(0, 1, 8, 8));
        actions.setBorder(BorderFactory.createEmptyBorder(8, 18, 14, 18));
        actions.add(changePassword);
        actions.add(deleteAccount);
        actions.add(close);
        add(actions, BorderLayout.CENTER);

        pack();
        setMinimumSize(new Dimension(320, getHeight()));
        setLocationRelativeTo(owner);
    }

    private void changePassword() {
        JPasswordField oldField = new JPasswordField(18);
        JPasswordField newField = new JPasswordField(18);
        JPasswordField confirmField = new JPasswordField(18);

        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("Текущий пароль:"));
        panel.add(oldField);
        panel.add(new JLabel("Новый пароль (минимум 4 символа):"));
        panel.add(newField);
        panel.add(new JLabel("Повторите новый пароль:"));
        panel.add(confirmField);

        int result = JOptionPane.showConfirmDialog(
                this, panel, "Смена пароля",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        String oldPassword = new String(oldField.getPassword());
        String newPassword = new String(newField.getPassword());
        String confirmation = new String(confirmField.getPassword());

        if (!newPassword.equals(confirmation)) {
            showError("Новые пароли не совпадают.");
            return;
        }

        try {
            database.changePassword(currentUser.getId(), oldPassword, newPassword);
            JOptionPane.showMessageDialog(this, "Пароль успешно изменён.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteAccount() {
        try {
            List<User> users = database.users();
            users.removeIf(user -> user.getId() == currentUser.getId());

            if (users.isEmpty()) {
                showError("Нет другого аккаунта, которому можно передать созданные таблицы.");
                return;
            }

            JComboBox<User> ownerChoice = new JComboBox<>(users.toArray(new User[0]));
            JPasswordField passwordField = new JPasswordField(18);

            JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
            panel.add(new JLabel("Передать все созданные вами таблицы аккаунту:"));
            panel.add(ownerChoice);
            panel.add(new JLabel("Введите пароль удаляемого аккаунта:"));
            panel.add(passwordField);

            int result = JOptionPane.showConfirmDialog(
                    this, panel, "Удаление аккаунта",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE
            );
            if (result != JOptionPane.OK_OPTION) return;

            User newOwner = (User) ownerChoice.getSelectedItem();
            if (newOwner == null) return;

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Аккаунт «" + currentUser.getLogin() + "» будет удалён.\n"
                            + "Все созданные им таблицы перейдут аккаунту «"
                            + newOwner.getLogin() + "».\n"
                            + "Содержимое таблиц сохранится. Продолжить?",
                    "Подтверждение удаления",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) return;

            database.deleteAccountTransfer(
                    currentUser.getId(),
                    new String(passwordField.getPassword()),
                    newOwner.getId()
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Аккаунт удалён. Созданные таблицы переданы пользователю «"
                            + newOwner.getLogin() + "»."
            );
            dispose();
            if (afterDelete != null) afterDelete.run();

        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message == null ? "Произошла ошибка." : message,
                "Ошибка",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
