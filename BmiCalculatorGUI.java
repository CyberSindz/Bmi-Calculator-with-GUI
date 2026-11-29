import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

//my bmi calculator but with a gui (swing) instead of the console
public class BmiCalculatorGUI extends JPanel {

    //my colours
    static final Color BLUE = new Color(40, 90, 160);
    static final Color PINK_BG = new Color(255, 228, 239);
    static final Color PINK = new Color(244, 143, 190);
    static final Color DEEP_PINK = new Color(190, 24, 93);

    //declaring my variables
    private CardLayout cards = new CardLayout(); //switches between my pages
    private UserStore users = new UserStore("bmi_users.txt"); //where accounts are saved
    private String currentUser = ""; //name of the person logged in

    //loading page
    private JLabel loadingLabel;
    private JProgressBar loadingBar;
    private int dots = 0;

    //login page
    private JTextField loginUser;
    private JPasswordField loginPass;
    private JLabel loginMsg;
    private JButton loginButton;

    //sign up page
    private JTextField signName, signUser;
    private JPasswordField signPass, signConfirm;
    private JLabel signMsg;
    private JButton signUpButton;

    //calculator page
    private JLabel welcomeLabel;
    private JTextField ageField, weightField, heightField;
    private JComboBox<String> unitBox;
    private JLabel weightLabel, heightLabel;
    private JButton calculateButton, clearButton;
    private JLabel bmiValueLabel, categoryLabel, statusLabel;
    private JTextArea reportArea;
    private BodyPanel bodyPanel;
    private JProgressBar calcBar;

    //constructor, builds all my pages
    public BmiCalculatorGUI() {
        setLayout(cards);
        setPreferredSize(new Dimension(580, 720));

        add(createLoadingPanel(), "loading");
        add(createLoginPanel(), "login");
        add(createSignUpPanel(), "signup");
        add(createCalculatorPanel(), "calculator");

        updateUnitLabels();
        cards.show(this, "loading"); //app starts on the loading page
        startLoading();
    }

    //main method
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            //so my colours show the same on every computer
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) {}

            JFrame frame = new JFrame("BMI Calculator");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new BmiCalculatorGUI());
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    //-------------------- loading page --------------------

    //intro animation with dots (same as my console one)
    private JPanel createLoadingPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BLUE);

        JPanel box = new JPanel(new GridLayout(0, 1, 0, 14));
        box.setOpaque(false);
        box.setPreferredSize(new Dimension(320, 120));

        JLabel title = new JLabel("BMI Calculator", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 30));

        loadingLabel = new JLabel("Loading BMI Calculator", SwingConstants.CENTER);
        loadingLabel.setForeground(Color.WHITE);
        loadingLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));

        loadingBar = new JProgressBar(0, 100);
        loadingBar.setForeground(PINK);
        loadingBar.setBackground(new Color(30, 70, 130));
        loadingBar.setBorderPainted(false);

        box.add(title);
        box.add(loadingLabel);
        box.add(loadingBar);
        panel.add(box);
        return panel;
    }

    //adds a dot every 500ms, then goes to the login page
    private void startLoading() {
        Timer t = new Timer(500, null);
        t.addActionListener(e -> {
            dots++;
            loadingLabel.setText("Loading BMI Calculator" + ".".repeat(Math.min(dots, 3)));
            loadingBar.setValue(Math.min(dots * 100 / 3, 100));
            if (dots == 4) { //one extra tick so the bar is seen full
                t.stop();
                cards.show(this, "login");
            }
        });
        t.start();
    }

    //-------------------- login page --------------------

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(createHeader("Login"), BorderLayout.NORTH);

        //gridbag with nothing special just keeps my form in the middle
        JPanel center = new JPanel(new GridBagLayout());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.setPreferredSize(new Dimension(300, 300));

        loginUser = new JTextField();
        loginPass = new JPasswordField();
        loginMsg = new JLabel(" ", SwingConstants.CENTER);

        loginButton = makeButton("Login", BLUE);
        loginButton.addActionListener(e -> doLogin());
        loginPass.addActionListener(e -> doLogin()); //enter key also logs in

        JButton goSignUp = makeLinkButton("No account? Sign up");
        goSignUp.addActionListener(e -> {
            setMessage(signMsg, " ", false);
            cards.show(this, "signup");
        });

        form.add(new JLabel("Username:"));
        form.add(loginUser);
        form.add(new JLabel("Password:"));
        form.add(loginPass);
        form.add(loginMsg);
        form.add(loginButton);
        form.add(goSignUp);

        center.add(form);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    //checks the username and password then opens the calculator
    private void doLogin() {
        String username = loginUser.getText().trim();
        String password = new String(loginPass.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            setMessage(loginMsg, "Enter your username and password.", true);
            return;
        }

        String displayName = users.login(username, password); //null = wrong details
        if (displayName == null) {
            setMessage(loginMsg, "Wrong username or password.", true);
            return;
        }

        currentUser = displayName;
        welcomeLabel.setText("Hi, " + currentUser + "!");
        loginPass.setText("");
        setMessage(loginMsg, " ", false);
        ageField.setText("");
        onClear();
        cards.show(this, "calculator");
    }

    //-------------------- sign up page --------------------

    private JPanel createSignUpPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(createHeader("Create an account"), BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 5));
        form.setPreferredSize(new Dimension(300, 440));

        signName = new JTextField();
        signUser = new JTextField();
        signPass = new JPasswordField();
        signConfirm = new JPasswordField();
        signMsg = new JLabel(" ", SwingConstants.CENTER);

        signUpButton = makeButton("Sign up", DEEP_PINK);
        signUpButton.addActionListener(e -> doSignUp());
        signConfirm.addActionListener(e -> doSignUp());

        JButton goLogin = makeLinkButton("Back to login");
        goLogin.addActionListener(e -> cards.show(this, "login"));

        form.add(new JLabel("Your name:"));
        form.add(signName);
        form.add(new JLabel("Username:"));
        form.add(signUser);
        form.add(new JLabel("Password (6+ characters):"));
        form.add(signPass);
        form.add(new JLabel("Confirm password:"));
        form.add(signConfirm);
        form.add(signMsg);
        form.add(signUpButton);
        form.add(goLogin);

        center.add(form);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    //validates the form and saves the new account
    private void doSignUp() {
        String fullName = signName.getText().trim();
        String username = signUser.getText().trim();
        String password = new String(signPass.getPassword());
        String confirm = new String(signConfirm.getPassword());

        if (fullName.isEmpty()) {
            setMessage(signMsg, "Enter your name.", true);
            return;
        }
        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            setMessage(signMsg, "Username: 3-20 letters, numbers or _", true);
            return;
        }
        if (password.length() < 6) {
            setMessage(signMsg, "Password must be 6+ characters.", true);
            return;
        }
        if (!password.equals(confirm)) {
            setMessage(signMsg, "Passwords do not match.", true);
            return;
        }
        if (users.exists(username)) {
            setMessage(signMsg, "That username is taken.", true);
            return;
        }

        try {
            users.register(username, fullName, password);
        } catch (IOException ex) {
            setMessage(signMsg, "Could not save the account.", true);
            return;
        }

        //back to login with the username already filled in
        loginUser.setText(username);
        loginPass.setText("");
        setMessage(loginMsg, "Account created. You can login now.", false);
        signName.setText("");
        signUser.setText("");
        signPass.setText("");
        signConfirm.setText("");
        setMessage(signMsg, " ", false);
        cards.show(this, "login");
    }

    //-------------------- calculator page --------------------

    private JPanel createCalculatorPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        //top bar with welcome message and logout
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BLUE);
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        welcomeLabel = new JLabel("Hi!");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 15));

        JLabel title = new JLabel("My BMI Calculator", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));

        JButton logoutButton = makeButton("Logout", DEEP_PINK);
        logoutButton.addActionListener(e -> {
            currentUser = "";
            cards.show(this, "login");
        });

        header.add(welcomeLabel, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(logoutButton, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);
        panel.add(createFormPanel(), BorderLayout.CENTER);
        panel.add(createResultPanel(), BorderLayout.SOUTH);
        return panel;
    }

    //input boxes and buttons
    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 20, 8, 20));

        ageField = new JTextField();
        panel.add(new JLabel("Your age:"));
        panel.add(ageField);

        //dropdown instead of my 1 or 2 menu
        unitBox = new JComboBox<>(new String[] { "Metric (kg, m)", "Imperial (lbs, in)" });
        unitBox.addActionListener(e -> updateUnitLabels());
        panel.add(new JLabel("Preferred unit:"));
        panel.add(unitBox);

        weightLabel = new JLabel();
        weightField = new JTextField();
        panel.add(weightLabel);
        panel.add(weightField);

        heightLabel = new JLabel();
        heightField = new JTextField();
        panel.add(heightLabel);
        panel.add(heightField);

        calculateButton = makeButton("Calculate BMI", BLUE);
        calculateButton.addActionListener(e -> onCalculate());
        heightField.addActionListener(e -> onCalculate()); //enter key also calculates

        //clear button is my "calculate another BMI? (Y/N)"
        clearButton = makeButton("Clear (calculate another)", DEEP_PINK);
        clearButton.addActionListener(e -> onClear());

        panel.add(calculateButton);
        panel.add(clearButton);
        return panel;
    }

    //pink result section
    private JPanel createResultPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBackground(PINK_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PINK, 2),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        //bmi number and category
        JPanel summary = new JPanel(new GridLayout(2, 1));
        summary.setOpaque(false);

        bmiValueLabel = new JLabel("Your BMI: --", SwingConstants.CENTER);
        bmiValueLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        bmiValueLabel.setForeground(DEEP_PINK);

        categoryLabel = new JLabel("Fill in the form and press Calculate", SwingConstants.CENTER);
        categoryLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        categoryLabel.setForeground(DEEP_PINK);

        summary.add(bmiValueLabel);
        summary.add(categoryLabel);

        //body drawing on the left, health report on the right
        JPanel middle = new JPanel(new BorderLayout(10, 0));
        middle.setOpaque(false);

        bodyPanel = new BodyPanel();

        reportArea = new JTextArea();
        reportArea.setEditable(false);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        reportArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        reportArea.setBackground(new Color(255, 245, 249));
        reportArea.setForeground(new Color(90, 20, 55));
        reportArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane scroll = new JScrollPane(reportArea);
        scroll.setBorder(BorderFactory.createLineBorder(PINK, 1));

        middle.add(bodyPanel, BorderLayout.WEST);
        middle.add(scroll, BorderLayout.CENTER);

        //loading bar and status for the calculating pause
        JPanel bottom = new JPanel(new GridLayout(2, 1, 0, 3));
        bottom.setOpaque(false);

        calcBar = new JProgressBar();
        calcBar.setForeground(DEEP_PINK);
        calcBar.setBackground(Color.WHITE);
        calcBar.setBorderPainted(false);
        calcBar.setPreferredSize(new Dimension(10, 8));

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(DEEP_PINK);

        bottom.add(calcBar);
        bottom.add(statusLabel);

        panel.add(summary, BorderLayout.NORTH);
        panel.add(middle, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        //wrapper so i get a gap around the pink box
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 12, 12, 12));
        wrapper.add(panel);
        return wrapper;
    }

    //-------------------- button actions --------------------

    //changes kg/m to lbs/in depending on the dropdown
    private void updateUnitLabels() {
        boolean isMetric = (unitBox.getSelectedIndex() == 0);
        weightLabel.setText(isMetric ? "Weight (kg):" : "Weight (lbs):");
        heightLabel.setText(isMetric ? "Height (m):" : "Height (in):");
    }

    //calculate button, this is the inside of my old do while loop
    private void onCalculate() {
        int unitChoice = unitBox.getSelectedIndex() + 1; //1 = metric, 2 = imperial like before

        try {
            int userAge = (int) getValidInput(ageField, "age", 1, 120);

            double weight;
            double height;
            if (unitChoice == 1) {
                weight = getValidInput(weightField, "weight (kg)", 10, 600);
                height = getValidInput(heightField, "height (m)", 0.5, 2.5);
            } else {
                weight = getValidInput(weightField, "weight (lbs)", 22, 1300);
                height = getValidInput(heightField, "height (in)", 20, 100);
            }

            //simulate calculation with pause (timer so the window doesnt freeze)
            calculateButton.setEnabled(false);
            calcBar.setIndeterminate(true);
            statusLabel.setText("Calculating your BMI...");

            final int age = userAge;
            Timer timer = new Timer(1000, evt -> {
                showResult(unitChoice, weight, height, age);
                calculateButton.setEnabled(true);
                calcBar.setIndeterminate(false);
                statusLabel.setText(" ");
            });
            timer.setRepeats(false);
            timer.start();

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid input", JOptionPane.WARNING_MESSAGE);
        }
    }

    //puts the results on the screen
    private void showResult(int unitChoice, double weight, double height, int age) {
        double bmi = calculateBMI(unitChoice, weight, height); //calling the bmi method

        //categorization
        String cat = CategorizeBmi(bmi);

        bmiValueLabel.setText(String.format("Your BMI: %.2f", bmi));
        categoryLabel.setText("You are: " + cat);
        categoryLabel.setForeground(colorForCategory(cat));

        bodyPanel.showBody(bmi, cat); //draws the body type
        reportArea.setText(getHealthReport(bmi, cat, currentUser, age));
    }

    //clear button
    private void onClear() {
        weightField.setText("");
        heightField.setText("");
        bmiValueLabel.setText("Your BMI: --");
        categoryLabel.setText("Fill in the form and press Calculate");
        categoryLabel.setForeground(DEEP_PINK);
        reportArea.setText("");
        statusLabel.setText(" ");
        bodyPanel.reset();
        weightField.requestFocus();
    }

    //-------------------- my methods --------------------

    //method used to validate user input.
    private double getValidInput(JTextField field, String label, double min, double max) {
        String text = field.getText().trim().replace(',', '.'); //1,75 also works

        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            field.requestFocus();
            throw new IllegalArgumentException("Invalid input for " + label + ". Please enter a number.");
        }

        if (value < min || value > max) {
            field.requestFocus();
            throw new IllegalArgumentException(String.format(
                    "Please enter a %s between %.1f and %.1f.", label, min, max));
        }
        return value;
    }

    // method used to calculate bmi.
    public static double calculateBMI(int unitChoice, double weight, double height) {
        double totalBMI;
        if (unitChoice == 1) {
            totalBMI = weight / (height * height);
        } else {
            totalBMI = (703 * weight) / (height * height); //fixed formula
        }
        return totalBMI;
    }

    //method to categorize after bmi
    public static String CategorizeBmi(double bmi) {
        String category;
        if (bmi < 18.5) {
            category = "Underweight";
        } else if (bmi < 25) {
            category = "Normal Weight";
        } else if (bmi < 30) {
            category = "Overweight";
        } else {
            category = "Obese";
        }
        return category;
    }

    //my health report, returns text now because i cant print in a gui
    private String getHealthReport(double bmi, String cat, String name, int age) {
        StringBuilder sb = new StringBuilder();
        sb.append("--- CURRENT HEALTH REPORT ---\n");
        sb.append("Health report for: ").append(name.toUpperCase()).append("\n");
        sb.append("Age: ").append(age).append("\n");
        sb.append(String.format("Current BMI: %.2f\n", bmi));
        sb.append("Status: ").append(cat).append("\n\n");

        //output tailored to bmi and user name
        if (bmi < 18.5) {
            sb.append("Take care of your health and diet, you are underweight, " + name + "!");
        } else if (bmi < 25) {
            sb.append("Your weight is normal. Keep up, " + name + "!");
        } else if (bmi < 30) {
            sb.append("You are overweight. Take care and fix your diet, " + name + "!");
        } else {
            sb.append("You are severely obese. Visit the clinic for guidance, " + name + "!!!");
        }
        sb.append("\n\n");

        //random motivational tip
        String[] tips = {
            "Remember: hydration is key!",
            "A short walk every day makes a difference.",
            "Balanced meals fuel your body best.",
            "Sleep well, it helps recovery."
        };
        int randomIndex = (int) (Math.random() * tips.length);
        sb.append("Tip for you: ").append(tips[randomIndex]).append("\n");
        sb.append("Tip: At age ").append(age).append(", regular exercise and balanced meals are key!");
        return sb.toString();
    }

    //colour of the category text
    private Color colorForCategory(String cat) {
        switch (cat) {
            case "Underweight":   return new Color(37, 99, 235);
            case "Normal Weight": return new Color(22, 128, 60);
            case "Overweight":    return new Color(194, 110, 0);
            default:              return new Color(190, 24, 60);
        }
    }

    //-------------------- small helpers for the look --------------------

    //blue bar at the top of the login and sign up pages
    private JPanel createHeader(String text) {
        JPanel panel = new JPanel();
        panel.setBackground(BLUE);
        JLabel label = new JLabel(text);
        label.setForeground(Color.WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 20));
        label.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        panel.add(label);
        return panel;
    }

    //normal coloured button
    private JButton makeButton(String text, Color bg) {
        JButton button = new JButton(text);
        button.setBackground(bg);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setOpaque(true);
        return button;
    }

    //button that looks like a link
    private JButton makeLinkButton(String text) {
        JButton button = new JButton(text);
        button.setForeground(BLUE);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    //red for errors, green for good messages
    private void setMessage(JLabel label, String text, boolean isError) {
        label.setForeground(isError ? new Color(200, 40, 40) : new Color(30, 140, 60));
        label.setText(text);
    }

    //-------------------- body drawing --------------------

    //draws a little pink body, wider when the bmi is higher
    static class BodyPanel extends JPanel {

        private static final Color FILL = new Color(249, 168, 212);

        private double scale = 1.0;       //how wide the body is right now
        private double targetScale = 1.0; //how wide it should end up
        private boolean hasResult = false;
        private String caption = "";
        private Timer anim;

        BodyPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(190, 240));
        }

        //called after a calculation, body grows into its shape
        void showBody(double bmi, String cat) {
            targetScale = Math.max(0.6, Math.min(2.0, 0.6 + (bmi - 15) * 0.05));
            scale = 0.5;
            caption = cat;
            hasResult = true;

            if (anim != null) anim.stop();
            anim = new Timer(15, e -> {
                scale += (targetScale - scale) * 0.15; //moves a bit closer every tick
                if (Math.abs(targetScale - scale) < 0.003) {
                    scale = targetScale;
                    anim.stop();
                }
                repaint();
            });
            anim.start();
        }

        //called by the clear button
        void reset() {
            if (anim != null) anim.stop();
            hasResult = false;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            double cx = getWidth() / 2.0; //middle of the panel

            //nothing calculated yet
            if (!hasResult) {
                g.setColor(DEEP_PINK);
                g.setFont(new Font("SansSerif", Font.ITALIC, 13));
                drawCentered(g, "Your body type", cx, 110);
                drawCentered(g, "will show here", cx, 130);
                g.dispose();
                return;
            }

            double s = scale;
            double shoulder = 26 * (0.8 + 0.2 * s); //shoulders change a little
            double waist = 20 * s;                  //waist and hips change a lot
            double hip = 24 * s;

            //shadow on the floor
            g.setColor(new Color(190, 24, 93, 40));
            g.fill(new Ellipse2D.Double(cx - 50, 205, 100, 12));

            //arms
            float armW = (float) (8 + 5 * s);
            double handOut = shoulder + 6 + 12 * s;
            limb(g, cx - shoulder + 2, 72, cx - handOut, 128, armW);
            limb(g, cx + shoulder - 2, 72, cx + handOut, 128, armW);

            //legs and feet
            float legW = (float) (12 + 8 * s);
            limb(g, cx - hip * 0.5, 140, cx - hip * 0.55, 198, legW);
            limb(g, cx + hip * 0.5, 140, cx + hip * 0.55, 198, legW);
            foot(g, cx - hip * 0.55, 202, legW);
            foot(g, cx + hip * 0.55, 202, legW);

            //torso (shoulders to waist to hips)
            Path2D.Double torso = new Path2D.Double();
            torso.moveTo(cx - shoulder, 68);
            torso.curveTo(cx - shoulder, 92, cx - waist, 90, cx - waist, 106);
            torso.curveTo(cx - waist, 122, cx - hip, 124, cx - hip, 144);
            torso.lineTo(cx + hip, 144);
            torso.curveTo(cx + hip, 124, cx + waist, 122, cx + waist, 106);
            torso.curveTo(cx + waist, 90, cx + shoulder, 92, cx + shoulder, 68);
            torso.closePath();
            g.setColor(FILL);
            g.fill(torso);
            g.setColor(DEEP_PINK);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(torso);

            //neck and head
            limb(g, cx, 54, cx, 68, 12);
            Ellipse2D.Double head = new Ellipse2D.Double(cx - 20, 16, 40, 40);
            g.setColor(FILL);
            g.fill(head);
            g.setColor(DEEP_PINK);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(head);

            //face
            g.fill(new Ellipse2D.Double(cx - 9, 33, 4, 4));
            g.fill(new Ellipse2D.Double(cx + 5, 33, 4, 4));
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - 8, 36, 16, 10, 200, 140, Arc2D.OPEN));

            //category under the body
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            drawCentered(g, caption, cx, 232);
            g.dispose();
        }

        //thick line with an outline (used for arms, legs, neck)
        private void limb(Graphics2D g, double x1, double y1, double x2, double y2, float w) {
            Line2D.Double line = new Line2D.Double(x1, y1, x2, y2);
            g.setStroke(new BasicStroke(w + 5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(DEEP_PINK);
            g.draw(line);
            g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(FILL);
            g.draw(line);
        }

        private void foot(Graphics2D g, double x, double y, float legW) {
            Ellipse2D.Double foot = new Ellipse2D.Double(x - legW * 0.7, y - 4, legW * 1.4, 10);
            g.setColor(FILL);
            g.fill(foot);
            g.setColor(DEEP_PINK);
            g.setStroke(new BasicStroke(2f));
            g.draw(foot);
        }

        private void drawCentered(Graphics2D g, String text, double cx, int y) {
            int w = g.getFontMetrics().stringWidth(text);
            g.drawString(text, (int) (cx - w / 2.0), y);
        }
    }

    //-------------------- accounts --------------------

    //saves accounts in a text file, one line each: username|name|salt|hash
    //password is never saved as plain text, only a salted hash
    static class UserStore {

        private final Path file;

        UserStore(String fileName) {
            file = Paths.get(fileName);
        }

        //reads every account from the file
        private List<String[]> readUsers() {
            List<String[]> list = new ArrayList<>();
            try {
                if (!Files.exists(file)) return list;
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String[] parts = line.split("\\|");
                    if (parts.length == 4) list.add(parts);
                }
            } catch (IOException e) {}
            return list;
        }

        boolean exists(String username) {
            for (String[] u : readUsers()) {
                if (u[0].equals(username.toLowerCase())) return true;
            }
            return false;
        }

        //adds a new account to the end of the file
        void register(String username, String displayName, String password) throws IOException {
            String salt = newSalt();
            String line = username.toLowerCase() + "|" + displayName.replace('|', ' ')
                    + "|" + salt + "|" + hash(salt, password) + "\n";
            Files.write(file, line.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }

        //returns the persons name if the details are right, null if not
        String login(String username, String password) {
            for (String[] u : readUsers()) {
                if (u[0].equals(username.toLowerCase())) {
                    byte[] typed = hash(u[2], password).getBytes(StandardCharsets.UTF_8);
                    byte[] saved = u[3].getBytes(StandardCharsets.UTF_8);
                    return MessageDigest.isEqual(typed, saved) ? u[1] : null;
                }
            }
            return null;
        }

        private String newSalt() {
            byte[] bytes = new byte[16];
            new SecureRandom().nextBytes(bytes);
            return Base64.getEncoder().encodeToString(bytes);
        }

        private String hash(String salt, String password) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] result = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
                return Base64.getEncoder().encodeToString(result);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
