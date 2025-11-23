import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import java.awt.Image;
import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebView;

/**
 * ClassroomApp with:
 * - professional Login / Register UI (Swing)
 * - embedded Google Form using JavaFX WebView (JFXPanel)
 * - non-blocking JavaFX init and non-freezing login flow
 * - persistent user storage (serialized) with SHA-256 password hashing
 *
 * Notes:
 * - Replace googleFormUrl with your real Google Form /viewform URL
 * - If your JDK doesn't bundle JavaFX, run with:
 *   --module-path "C:\path\to\javafx-sdk\lib" --add-modules javafx.controls,javafx.web,javafx.swing
 */
public class ClassroomApp {

    // ----- Persistent user model and store -----
    static class User implements Serializable {
        private static final long serialVersionUID = 1L;
        String name;
        String roll;
        String email;
        String passwordHash;

        User(String name, String roll, String email, String passwordPlain) {
            this.name = name;
            this.roll = roll;
            this.email = email;
            this.passwordHash = hash(passwordPlain);
        }

        boolean matchesPassword(String plain) {
            return passwordHash.equals(hash(plain));
        }

        private static String hash(String input) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                for (byte b : digest) sb.append(String.format("%02x", b));
                return sb.toString();
            } catch (NoSuchAlgorithmException e) {
                throw new RuntimeException("SHA-256 not available", e);
            }
        }
    }

    static class UserStore implements Serializable {
        private static final long serialVersionUID = 1L;
        private final Map<String, User> byEmail = new HashMap<>();

        boolean register(User user) {
            if (byEmail.containsKey(user.email)) return false;
            byEmail.put(user.email, user);
            return true;
        }

        User login(String email, String passwordPlain) {
            User u = byEmail.get(email);
            return (u != null && u.matchesPassword(passwordPlain)) ? u : null;
        }

        void saveToFile(File f) throws IOException {
            File parent = f.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(f))) {
                oos.writeObject(this);
            }
        }

        static UserStore loadFromFile(File f) throws IOException, ClassNotFoundException {
            if (!f.exists()) return new UserStore();
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
                Object obj = ois.readObject();
                if (obj instanceof UserStore) return (UserStore) obj;
                else return new UserStore();
            }
        }
    }

    // ----- Storage helper -----
    static File getStoreFile() {
        String userHome = System.getProperty("user.home");
        return Path.of(userHome, ".classroomapp", "users.dat").toFile();
    }

    // ----- FX init tracking (non-blocking) -----
    private static final AtomicBoolean fxInitialized = new AtomicBoolean(false);

    static void initJavaFxAsync() {
        if (fxInitialized.get()) return;
        SwingUtilities.invokeLater(() -> {
            try {
                new JFXPanel(); // bootstraps JavaFX runtime
            } catch (Throwable t) {
                System.err.println("JavaFX init error: " + t.getMessage());
            } finally {
                fxInitialized.set(true);
            }
        });
    }

    static JFXPanel createWebViewPanel(String url) {
        initJavaFxAsync();
        JFXPanel fxPanel = new JFXPanel();
        Platform.runLater(() -> {
            WebView webView = new WebView();
            webView.getEngine().load(url);
            Scene scene = new Scene(webView);
            fxPanel.setScene(scene);
        });
        fxPanel.setPreferredSize(new Dimension(800, 600));
        return fxPanel;
    }

    static void openInBrowser(String url) {
        try { Desktop.getDesktop().browse(new URI(url)); }
        catch (Exception e) { JOptionPane.showMessageDialog(null, "Unable to open browser:\n" + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
    }

    static JComponent htmlPane(String html) {
        JEditorPane pane = new JEditorPane("text/html", html);
        pane.setEditable(false);
        JScrollPane scroll = new JScrollPane(pane);
        scroll.setPreferredSize(new Dimension(600, 360));
        return scroll;
    }

    // ----- Main UI -----
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UserStore store;
            try {
                store = UserStore.loadFromFile(getStoreFile());
            } catch (Exception ex) {
                ex.printStackTrace();
                store = new UserStore();
            }

            JFrame frame = new JFrame("SK Classroom");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1000, 700);
            frame.setLocationRelativeTo(null);

            CardLayout rootLayout = new CardLayout();
            JPanel root = new JPanel(rootLayout);

            final User[] currentUser = new User[1];

            JPanel loginPanel = buildLoginPanel(frame, store, u -> {
                currentUser[0] = u;
                // classroom panel added after successful login in login handler
            }, rootLayout, root, store);

            JPanel registerPanel = buildRegisterPanel(frame, store, rootLayout, root);

            root.add(loginPanel, "login");
            root.add(registerPanel, "register");

            rootLayout.show(root, "login");
            frame.setContentPane(root);

		// load application icons from classpath and set them on the frame
try {
    List<Image> icons = new ArrayList<>();
    icons.add(ImageIO.read(new File("resources/icons/skcr16.png"));
    icons.add(ImageIO.read(new File("resources/icons/skcr32.png"));
    icons.add(ImageIO.read(new File("resources/icons/skcr64.png"));
    icons.add(ImageIO.read(new File("resources/icons/skcr128.png"));
    frame.setIconImages(icons);
} catch (Exception ex) {
    System.err.println("Could not load app icons: " + ex.getMessage());
}	
		
            frame.setVisible(true);
        });
    }

    // ----- Improved Login Panel (professional, centered) -----
    static JPanel buildLoginPanel(JFrame frame, UserStore store, java.util.function.Consumer<User> onLoginSuccess,
                                  CardLayout layout, JPanel root, UserStore userStore) {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Color.WHITE);

        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(200,200,200)),
                new EmptyBorder(24, 30, 24, 30)));
        card.setPreferredSize(new Dimension(480, 320));
        card.setBackground(Color.WHITE);

        JLabel title = new JLabel("Welcome Back");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setForeground(new Color(30, 30, 30));
        card.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8,8,8,8);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridx = 0; gc.gridy = 0; gc.gridwidth = 1;
        JLabel emailLabel = new JLabel("Email");
        emailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        form.add(emailLabel, gc);

        JTextField emailField = new JTextField();
        emailField.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        gc.gridy = 1; form.add(emailField, gc);

        gc.gridy = 2;
        JLabel pwdLabel = new JLabel("Password");
        pwdLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        form.add(pwdLabel, gc);

        JPasswordField pwdField = new JPasswordField();
        pwdField.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        gc.gridy = 3; form.add(pwdField, gc);

        card.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setBackground(Color.WHITE);
        JButton loginBtn = new JButton("Login");
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        loginBtn.setBackground(new Color(10, 120, 200));
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFocusPainted(false);
        loginBtn.setPreferredSize(new Dimension(120, 36));

        JButton toRegister = new JButton("Create Account");
        toRegister.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        toRegister.setBorderPainted(false);
        toRegister.setContentAreaFilled(false);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(Color.WHITE);
        right.add(toRegister);
        right.add(loginBtn);

        actions.add(right, BorderLayout.SOUTH);
        card.add(actions, BorderLayout.SOUTH);

        // Non-blocking login handler using SwingWorker
        loginBtn.addActionListener((ActionEvent e) -> {
            User u = store.login(emailField.getText().trim(), new String(pwdField.getPassword()));
            if (u == null) {
                JOptionPane.showMessageDialog(card, "Invalid credentials.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }

            initJavaFxAsync();

            final JDialog progress = new JDialog(frame, "Please wait...", true);
            progress.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            progress.setLayout(new BorderLayout(8, 8));
            progress.add(new JLabel("Initializing classroom..."), BorderLayout.CENTER);
            progress.setSize(320, 100);
            progress.setLocationRelativeTo(frame);

            SwingWorker<JPanel, Void> worker = new SwingWorker<>() {
                @Override
                protected JPanel doInBackground() throws Exception {
                    int waited = 0;
                    while (!fxInitialized.get() && waited < 5000) {
                        Thread.sleep(50);
                        waited += 50;
                    }
                    return buildClassroomPanel(frame, u, layout, root);
                }

                @Override
                protected void done() {
                    try {
                        JPanel classroom = get();
                        root.add(classroom, "classroom");
                        layout.show(root, "classroom");
                        onLoginSuccess.accept(u);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(frame, "Startup failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    } finally {
                        progress.dispose();
                    }
                }
            };

            worker.execute();
            progress.setVisible(true);
        });

        toRegister.addActionListener(e -> layout.show(root, "register"));

        outer.add(card);
        return outer;
    }

    // ----- Improved Register Panel (professional, centered) -----
    static JPanel buildRegisterPanel(JFrame frame, UserStore store, CardLayout layout, JPanel root) {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Color.WHITE);

        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(200,200,200)),
                new EmptyBorder(20, 28, 20, 28)));
        card.setPreferredSize(new Dimension(520, 380));
        card.setBackground(Color.WHITE);

        JLabel title = new JLabel("Create Your Account");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 8, 8, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0; gc.gridy = 0;
        form.add(new JLabel("Full Name"), gc);
        JTextField nameField = new JTextField(); nameField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gc.gridy = 1; form.add(nameField, gc);

        gc.gridy = 2;
        form.add(new JLabel("Roll Number"), gc);
        JTextField rollField = new JTextField(); rollField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gc.gridy = 3; form.add(rollField, gc);

        gc.gridy = 4;
        form.add(new JLabel("Email"), gc);
        JTextField emailField = new JTextField(); emailField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gc.gridy = 5; form.add(emailField, gc);

        gc.gridy = 6;
        form.add(new JLabel("Password"), gc);
        JPasswordField pwdField = new JPasswordField(); pwdField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gc.gridy = 7; form.add(pwdField, gc);

        card.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setBackground(Color.WHITE);
        JButton registerBtn = new JButton("Register");
        registerBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        registerBtn.setBackground(new Color(10, 120, 200));
        registerBtn.setForeground(Color.WHITE);
        registerBtn.setPreferredSize(new Dimension(120, 36));
        JButton back = new JButton("Back to Login"); back.setBorderPainted(false); back.setContentAreaFilled(false);
        actions.add(back); actions.add(registerBtn);
        card.add(actions, BorderLayout.SOUTH);

        registerBtn.addActionListener(e -> {
            User u = new User(nameField.getText().trim(), rollField.getText().trim(), emailField.getText().trim(), new String(pwdField.getPassword()));
            if (u.name.isEmpty() || u.roll.isEmpty() || u.email.isEmpty() || u.passwordHash.isEmpty()) {
                JOptionPane.showMessageDialog(card, "All fields are required.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (store.register(u)) {
                try {
                    store.saveToFile(getStoreFile());
                } catch (IOException ioe) {
                    ioe.printStackTrace();
                    JOptionPane.showMessageDialog(card, "Account created but saving failed: " + ioe.getMessage(), "Warning", JOptionPane.WARNING_MESSAGE);
                }
                JOptionPane.showMessageDialog(card, "Account created. Please login.", "Success", JOptionPane.INFORMATION_MESSAGE);
                layout.show(root, "login");
            } else {
                JOptionPane.showMessageDialog(card, "Email already registered.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        back.addActionListener(e -> layout.show(root, "login"));

        // wrap card in a scroll pane so long forms get a vertical scrollbar
	JScrollPane scroll = new JScrollPane(card,
        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
	scroll.setBorder(null);
	scroll.getViewport().setBackground(Color.WHITE);
	scroll.setPreferredSize(new Dimension(540, 420)); // adjust size as needed

	outer.add(scroll);
	return outer;
    }

    // ----- Classroom Panel with embedded Google Form in Tests tab -----
    static JPanel buildClassroomPanel(JFrame frame, User user, CardLayout layout, JPanel root) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        JLabel profile = new JLabel("Profile: Name: " + user.name + "   |   Roll N.o: " + user.roll);
        profile.setFont(new Font("Segoe UI", Font.BOLD, 16));
        profile.setForeground(new Color(15, 90, 160));
        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> layout.show(root, "login"));
        top.add(profile, BorderLayout.WEST);
        top.add(logout, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // Replace this with your actual Google Form view URL
        String googleFormUrl = "https://sanjaykumaran.neocities.org/classroom/home/";

        JPanel tests = new JPanel(new BorderLayout());
        tests.setBorder(new EmptyBorder(8, 8, 8, 8));
        JFXPanel webPanel = createWebViewPanel(googleFormUrl);
        tests.add(webPanel, BorderLayout.CENTER);

        String hwHtml = "<html><body style='font-family:Segoe UI, sans-serif; padding:10px;'>" +
                "<h2>Homework</h2><p>Read Chapter 3 and solve problems 1\u201310.</p>" +
                "<p>If the embedded content is not interactive, open the full form using the button below.</p></body></html>";
        

        tabs.addTab("Classroom", tests);

        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }
}