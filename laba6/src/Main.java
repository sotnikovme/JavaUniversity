import core.AppLog;
import core.Group;
import core.Settings;
import model.CargoClass;
import model.User;
import model.Vehicle;
import service.Checkpoint;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;


public class Main {
    private final Path projectDir = findProjectDirectory();
    private final CRUD crud = new CRUD();
    private final DbHelper db = new DbHelper(projectDir.resolve("data"), crud);
    private Settings settings;
    private AppLog log;
    private User current;
    private JFrame frame;
    private JTable vehicleTable;
    private DefaultTableModel vehicleModel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new Main().start();
            }
        });
    }

    private void start() {
        try {
            settings = Settings.load(projectDir.resolve("settings.properties"));
            log = new AppLog(projectDir.resolve("logs").resolve("app.log"), settings.debug);
            db.load();
            log.info("Database loaded: users=" + crud.users().size() + ", vehicles=" + crud.vehicles().size());
            User configured = crud.findUser(settings.login);
            if (configured == null) {
                crud.addUser(settings.login, settings.password, settings.group);
                db.save();
                log.info("User created from settings; database saved");
            } else if (!configured.getPassword().equals(settings.password) || configured.getGroup() != settings.group) {
                crud.changeUser(configured.getId(), settings.login, settings.password, settings.group);
                db.save();
                log.info("User updated from settings; database saved");
            }
            String last = db.loadCurrentUser();
            current = login(last);
            if (current == null) return;
            db.saveCurrentUser(current);
            log.info("Program started: " + current.getLogin());
            if (settings.autotests) autotests();
            createWindow();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Не удалось запустить приложение: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            if (log != null) log.error(e.toString());
        }
    }

    private static Path findProjectDirectory() {
        Path working = Paths.get("").toAbsolutePath();
        if (working.resolve("settings.properties").toFile().exists()) return working;
        Path lab = working.resolve("laba6");
        if (lab.resolve("settings.properties").toFile().exists()) return lab;
        Path sourceLab = Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().getPath()).toAbsolutePath();
        Path parent = sourceLab.getParent();
        if (parent != null && parent.resolve("settings.properties").toFile().exists()) return parent;
        return working;
    }

    private User login(String last) {
        for (int attempt = 0; attempt < 3; attempt++) {
            String initial = "";
            if (crud.findUser(last) != null) {
                initial = last;
            }
            JTextField name = new JTextField(initial, 18);
            JPasswordField password = new JPasswordField(18);
            JPanel panel = new JPanel(new GridLayout(2, 2, 5, 5));
            panel.add(new JLabel("Логин:")); panel.add(name);
            panel.add(new JLabel("Пароль:")); panel.add(password);
            int result = JOptionPane.showConfirmDialog(null, panel, "Вход в систему", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return null;
            User user = crud.findUser(name.getText().trim());
            if (user != null && user.getPassword().equals(new String(password.getPassword()))) return user;
            log.error("Failed login attempt: " + name.getText().trim());
            JOptionPane.showMessageDialog(null, "Неверный логин или пароль.");
        }
        return null;
    }

    private void createWindow() {
        frame = new JFrame("Лабораторная работа 6 — транспортный пункт контроля");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(6, 6));
        vehicleModel = new DefaultTableModel(new Object[] {"ID", "Тип", "Габарит, см", "Вес, кг", "Скорость, км/ч", "Груз"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        vehicleTable = new JTable(vehicleModel);
        frame.add(new JScrollPane(vehicleTable), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addButton(buttons, "Добавить", () -> addVehicle());
        addButton(buttons, "Изменить", () -> editVehicle());
        addButton(buttons, "Удалить", () -> deleteVehicle());
        addButton(buttons, "Проверить КПП", () -> checkVehicle());
        addButton(buttons, "Сохранить", () -> save("manual save"));
        addButton(buttons, "Загрузить", () -> load());
        if (current.getGroup() == Group.ROOT) addButton(buttons, "Пользователи", () -> usersMenu());
        addButton(buttons, "О программе", () -> showInfo());
        frame.add(buttons, BorderLayout.NORTH);
        frame.add(new JLabel("Пользователь: " + current.getLogin() + " (" + current.getGroup() + ")"), BorderLayout.SOUTH);
        refreshVehicles();
        frame.setSize(850, 420);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void addButton(JPanel panel, String title, final Runnable action) {
        JButton button = new JButton(title);
        button.addActionListener(e -> action.run());
        panel.add(button);
    }

    private void refreshVehicles() {
        vehicleModel.setRowCount(0);
        for (Vehicle v : crud.vehicles()) vehicleModel.addRow(new Object[] {
                v.getId(), v.getType(), v.getDimensions(), v.getWeight(), v.getSpeed(), v.getCargoClass()
        });
    }

    private Vehicle vehicleForm(Vehicle old) {
        JComboBox<String> type = new JComboBox<String>(new String[] {"CAR", "BUS", "TRUCK", "TRAILER", "CAR_WITH_TRAILER"});
        String dimensionsValue = "";
        String weightValue = "";
        String speedValue = "";
        if (old != null) {
            dimensionsValue = String.valueOf(old.getDimensions());
            weightValue = String.valueOf(old.getWeight());
            speedValue = String.valueOf(old.getSpeed());
        }
        JTextField dimensions = new JTextField(dimensionsValue);
        JTextField weight = new JTextField(weightValue);
        JTextField speed = new JTextField(speedValue);
        JComboBox<CargoClass> cargo = new JComboBox<CargoClass>(CargoClass.values());
        if (old != null) { type.setSelectedItem(old.getType()); cargo.setSelectedItem(old.getCargoClass()); }
        JPanel panel = new JPanel(new GridLayout(5, 2, 5, 5));
        panel.add(new JLabel("Тип:")); panel.add(type);
        panel.add(new JLabel("Габарит, см:")); panel.add(dimensions);
        panel.add(new JLabel("Вес, кг:")); panel.add(weight);
        panel.add(new JLabel("Скорость, км/ч:")); panel.add(speed);
        panel.add(new JLabel("Класс груза:")); panel.add(cargo);
        String title = "Новый транспорт";
        if (old != null) {
            title = "Изменить транспорт";
        }
        if (JOptionPane.showConfirmDialog(frame, panel, title, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return null;
        return CRUD.createVehicle((String) type.getSelectedItem(), Integer.parseInt(dimensions.getText().trim()),
                Integer.parseInt(weight.getText().trim()), Integer.parseInt(speed.getText().trim()), (CargoClass) cargo.getSelectedItem());
    }

    private void addVehicle() {
        try {
            Vehicle v = vehicleForm(null);
            if (v != null) {
                long id = crud.addVehicle(v);
                save("added vehicle " + id);
                refreshVehicles();
            }
        }
        catch (Exception e) { error(e); }
    }

    private void editVehicle() {
        Vehicle old = selectedVehicle();
        if (old == null) return;
        try {
            Vehicle v = vehicleForm(old);
            if (v == null) return;
            crud.changeVehicle(old.getId(), v);
            save("updated vehicle " + old.getId());
            refreshVehicles();
        } catch (Exception e) {
            error(e);
        }
    }

    private void deleteVehicle() {
        Vehicle v = selectedVehicle(); if (v == null) return;
        if (JOptionPane.showConfirmDialog(frame, "Удалить транспорт с ID " + v.getId() + "?", "Подтверждение", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try {
                crud.deleteVehicle(v.getId());
                save("deleted vehicle " + v.getId()); refreshVehicles();
            }
            catch (Exception e) { error(e); }
        }
    }

    private Vehicle selectedVehicle() {
        int row = vehicleTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(frame, "Сначала выберите транспорт в таблице."); return null; }
        return crud.getVehicle(Long.parseLong(vehicleModel.getValueAt(row, 0).toString()));
    }

    private void checkVehicle() {
        Vehicle v = selectedVehicle(); if (v == null) return;
        Checkpoint checkpoint = new Checkpoint();
        boolean pass = checkpoint.Pass(v);
        if (pass) {
            JOptionPane.showMessageDialog(frame, "Проезд разрешён.");
        } else {
            JOptionPane.showMessageDialog(frame, "Проезд запрещён: " + checkpoint.getReason());
        }
        log.debug("Checkpoint: vehicle=" + v.getId() + ", allowed=" + pass + ", reason=" + checkpoint.getReason());
    }

    private void usersMenu() {
        if (current.getGroup() != Group.ROOT) return;
        String[] options = {"Список", "Добавить", "Изменить", "Удалить", "Отмена"};
        int action = JOptionPane.showOptionDialog(frame, "Управление пользователями", "Пользователи", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        try {
            if (action == 0) {
                String text = "";
                for (User u : crud.users()) {
                    text = text + u + "\n";
                }
                if (text.equals("")) {
                    JOptionPane.showMessageDialog(frame, "Список пуст.");
                } else {
                    JOptionPane.showMessageDialog(frame, text);
                }
            } else if (action == 1) {
                UserInput in = userForm(null);
                if (in != null) { User u = crud.addUser(in.login, in.password, in.group); save("added user " + u.getId()); }
            } else if (action == 2) {
                long id = askId("ID пользователя для изменения:");
                if (id == current.getId()) throw new IllegalArgumentException("Нельзя изменить текущую учётную запись во время сеанса");
                User old = crud.getUser(id); if (old == null) throw new IllegalArgumentException("Пользователь не найден");
                UserInput in = userForm(old);
                if (in != null) { crud.changeUser(id, in.login, in.password, in.group); save("updated user " + id); }
            } else if (action == 3) {
                long id = askId("ID пользователя для удаления:");
                if (id == current.getId()) throw new IllegalArgumentException("Нельзя удалить текущую учётную запись");
                crud.deleteUser(id); save("deleted user " + id);
            }
        } catch (Exception e) { error(e); }
    }

    private static class UserInput { String login, password; Group group; }
    private UserInput userForm(User old) {
        String loginValue = "";
        String passwordValue = "";
        if (old != null) {
            loginValue = old.getLogin();
            passwordValue = old.getPassword();
        }
        JTextField login = new JTextField(loginValue);
        JPasswordField password = new JPasswordField(passwordValue);
        JComboBox<Group> group = new JComboBox<Group>(Group.values());
        if (old != null) group.setSelectedItem(old.getGroup());
        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 5));
        panel.add(new JLabel("Логин:")); panel.add(login); panel.add(new JLabel("Пароль:")); panel.add(password); panel.add(new JLabel("Группа:")); panel.add(group);
        String title = "Новый пользователь";
        if (old != null) {
            title = "Изменить пользователя";
        }
        if (JOptionPane.showConfirmDialog(frame, panel, title, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return null;
        UserInput result = new UserInput(); result.login = login.getText().trim(); result.password = new String(password.getPassword()); result.group = (Group) group.getSelectedItem(); return result;
    }

    private long askId(String prompt) { return Long.parseLong(JOptionPane.showInputDialog(frame, prompt)); }
    private void save(String reason) {
        try { db.save(); log.info("Database saved: " + reason); }
        catch (IOException e) { error(e); }
    }
    private void load() {
        try {
            db.load(); log.info("Database loaded: users=" + crud.users().size() + ", vehicles=" + crud.vehicles().size());
            if (!sameSession()) { JOptionPane.showMessageDialog(frame, "Текущая учётная запись изменилась. Выполните вход снова."); frame.dispose(); current = login(db.loadCurrentUser()); if (current == null) return; db.saveCurrentUser(current); createWindow(); }
            refreshVehicles();
            JOptionPane.showMessageDialog(frame, "Данные загружены. Транспорт: " + crud.vehicles().size() + ", пользователи: " + crud.users().size());
        } catch (Exception e) { error(e); }
    }
    private boolean sameSession() {
        User user = crud.getUser(current.getId());
        return user != null && user.getLogin().equals(current.getLogin()) && user.getPassword().equals(current.getPassword()) && user.getGroup() == current.getGroup();
    }
    private void showInfo() {
        if (current.getGroup() == Group.ROOT) JOptionPane.showMessageDialog(frame, "Отладка: " + settings.debug + "; транспорт: " + crud.vehicles().size() + "; пользователи: " + crud.users().size());
        log.debug("State: vehicles=" + crud.vehicles().size() + ", users=" + crud.users().size());
    }
    private void error(Exception e) { JOptionPane.showMessageDialog(frame, e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE); log.error(e.toString()); }
    private void autotests() {
        Checkpoint cp = new Checkpoint(); int passed = 0;
        if (cp.Pass(CRUD.createVehicle("CAR", 470, 1800, 55, CargoClass.SAFE))) passed++;
        if (!cp.Pass(CRUD.createVehicle("CAR", 520, 1800, 55, CargoClass.SAFE))) passed++;
        if (!cp.Pass(CRUD.createVehicle("CAR", 470, 1800, 20, CargoClass.FLAMMABLE))) passed++;
        if (!cp.Pass(CRUD.createVehicle("TRUCK", 1100, 11000, 25, CargoClass.EXPLOSIVE))) passed++;
        log.info("Self-tests: " + passed + "/4 passed");
    }
}
