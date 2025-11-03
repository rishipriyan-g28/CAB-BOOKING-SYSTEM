import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class CabBookingAWT {
    public static void main(String[] args) {
        new LoginAWT();
    }
}

/* ---------------- DATABASE CONNECTION ---------------- */
class DBConnection {
    static final String URL = "jdbc:mysql://localhost:3306/cab_booking?useSSL=false&allowPublicKeyRetrieval=true";
    static final String USER = "root";
    static final String PASS = "502040";

    public static Connection getConnection() throws SQLException {
        try {
            // Explicitly load the new MySQL JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println("❌ MySQL JDBC Driver not found!");
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }
}


/* ---------------- LOGIN PAGE ---------------- */
class LoginAWT extends Frame implements ActionListener {
    Label lblUser, lblPass, lblType, lblMsg;
    TextField txtUser, txtPass;
    Choice userType;
    Button btnLogin, btnSignup;

    public LoginAWT() {
        setTitle("Cab Booking Login");
        setSize(400, 300);
        setLayout(null);
        setLocationRelativeTo(null);
        setBackground(new Color(240, 248, 255));

        lblType = new Label("User Type:");
        lblType.setBounds(50, 50, 80, 25);
        add(lblType);

        userType = new Choice();
        userType.add("Customer");
        userType.add("Admin");
        userType.setBounds(150, 50, 180, 25);
        add(userType);

        lblUser = new Label("Username:");
        lblUser.setBounds(50, 90, 80, 25);
        add(lblUser);

        txtUser = new TextField();
        txtUser.setBounds(150, 90, 180, 25);
        add(txtUser);

        lblPass = new Label("Password:");
        lblPass.setBounds(50, 130, 80, 25);
        add(lblPass);

        txtPass = new TextField();
        txtPass.setEchoChar('*');
        txtPass.setBounds(150, 130, 180, 25);
        add(txtPass);

        btnLogin = new Button("Login");
        btnLogin.setBounds(150, 170, 80, 30);
        btnLogin.addActionListener(this);
        add(btnLogin);

        btnSignup = new Button("Sign Up");
        btnSignup.setBounds(240, 170, 80, 30);
        btnSignup.addActionListener(this);
        add(btnSignup);

        lblMsg = new Label(" ");
        lblMsg.setBounds(50, 220, 300, 25);
        lblMsg.setForeground(Color.RED);
        add(lblMsg);

        setVisible(true);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); }
        });
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnSignup) {
            dispose();
            new SignupAWT();
            return;
        }

        String user = txtUser.getText().trim();
        String pass = txtPass.getText().trim();
        String type = userType.getSelectedItem();

        if (user.isEmpty() || pass.isEmpty()) {
            lblMsg.setText("Please fill all fields!");
            return;
        }

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT * FROM users WHERE username=? AND password=? AND user_type=?")) {
            ps.setString(1, user);
            ps.setString(2, pass);
            ps.setString(3, type);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                dispose();
                if (type.equals("Admin")) new AdminAWT();
                else new CustomerAWT(user);
            } else {
                lblMsg.setText("Invalid credentials!");
            }
        } catch (SQLException ex) {
            lblMsg.setText("DB Error: " + ex.getMessage());
        }
    }
}
/* ---------------- SIGNUP PAGE (Fixed) ---------------- */
class SignupAWT extends Frame implements ActionListener {
    Label lblUser, lblPass, lblMsg;
    TextField txtUser, txtPass;
    Button btnRegister, btnBack;

    public SignupAWT() {
        setTitle("Sign Up - Cab Booking");
        setSize(400, 250);
        setLayout(null);
        setLocationRelativeTo(null);
        setBackground(new Color(255, 250, 240));

        lblUser = new Label("Username:");
        lblUser.setBounds(50, 60, 80, 25);
        add(lblUser);

        txtUser = new TextField();
        txtUser.setBounds(150, 60, 180, 25);
        add(txtUser);

        lblPass = new Label("Password:");
        lblPass.setBounds(50, 100, 80, 25);
        add(lblPass);

        txtPass = new TextField();
        txtPass.setEchoChar('*');
        txtPass.setBounds(150, 100, 180, 25);
        add(txtPass);

        btnRegister = new Button("Register");
        btnRegister.setBounds(150, 140, 80, 30);
        btnRegister.addActionListener(this);
        add(btnRegister);

        btnBack = new Button("Back");
        btnBack.setBounds(240, 140, 80, 30);
        btnBack.addActionListener(this);
        add(btnBack);

        lblMsg = new Label(" ");
        lblMsg.setBounds(50, 180, 300, 25);
        lblMsg.setForeground(Color.RED);
        add(lblMsg);

        setVisible(true);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); new LoginAWT(); }
        });
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnBack) {
            dispose();
            new LoginAWT();
            return;
        }

        String user = txtUser.getText().trim();
        String pass = txtPass.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            lblMsg.setText("Please fill all fields!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            // 🔹 1. Check if username already exists
            PreparedStatement check = con.prepareStatement("SELECT * FROM users WHERE username=?");
            check.setString(1, user);
            ResultSet rs = check.executeQuery();

            if (rs.next()) {
                lblMsg.setText("Username already exists!");
                return;
            }

            // 🔹 2. Insert new user
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO users (username, password, user_type) VALUES (?, ?, 'Customer')");
            ps.setString(1, user);
            ps.setString(2, pass);
            ps.executeUpdate();

            lblMsg.setForeground(Color.GREEN);
            lblMsg.setText("Signup successful! Redirecting to login...");

            new java.util.Timer().schedule(new java.util.TimerTask() {
                public void run() {
                    dispose();
                    new LoginAWT();
                }
            }, 2000);

        } catch (SQLException ex) {
            lblMsg.setText("DB Error: " + ex.getMessage());
        }
    }
}


/* ---------------- CUSTOMER BOOKING ---------------- */
class CustomerAWT extends Frame implements ActionListener {
    String username;
    Label lblName, lblPhone, lblPickup, lblDrop, lblCab, lblMsg;
    TextField txtName, txtPhone, txtPickup, txtDrop;
    Choice cabType;
    Button btnSubmit, btnClear, btnLogout;

    public CustomerAWT(String username) {
        this.username = username;
        setTitle("Cab Booking - " + username);
        setSize(500, 400);
        setLayout(null);
        setLocationRelativeTo(null);
        setBackground(new Color(245, 255, 250));

        lblName = new Label("Name:");
        lblName.setBounds(50, 50, 100, 25);
        add(lblName);
        txtName = new TextField();
        txtName.setBounds(160, 50, 250, 25);
        add(txtName);

        lblPhone = new Label("Phone:");
        lblPhone.setBounds(50, 90, 100, 25);
        add(lblPhone);
        txtPhone = new TextField();
        txtPhone.setBounds(160, 90, 250, 25);
        add(txtPhone);

        lblPickup = new Label("Pickup:");
        lblPickup.setBounds(50, 130, 100, 25);
        add(lblPickup);
        txtPickup = new TextField();
        txtPickup.setBounds(160, 130, 250, 25);
        add(txtPickup);

        lblDrop = new Label("Drop:");
        lblDrop.setBounds(50, 170, 100, 25);
        add(lblDrop);
        txtDrop = new TextField();
        txtDrop.setBounds(160, 170, 250, 25);
        add(txtDrop);

        lblCab = new Label("Cab Type:");
        lblCab.setBounds(50, 210, 100, 25);
        add(lblCab);
        cabType = new Choice();
        cabType.add("Mini");
        cabType.add("Sedan");
        cabType.add("SUV");
        cabType.add("Luxury");
        cabType.setBounds(160, 210, 250, 25);
        add(cabType);

        btnSubmit = new Button("Submit");
        btnSubmit.setBounds(50, 260, 100, 30);
        btnSubmit.addActionListener(this);
        add(btnSubmit);

        btnClear = new Button("Clear");
        btnClear.setBounds(170, 260, 100, 30);
        btnClear.addActionListener(this);
        add(btnClear);

        btnLogout = new Button("Logout");
        btnLogout.setBounds(290, 260, 100, 30);
        btnLogout.addActionListener(this);
        add(btnLogout);

        lblMsg = new Label(" ");
        lblMsg.setBounds(50, 310, 400, 25);
        lblMsg.setForeground(Color.RED);
        add(lblMsg);

        setVisible(true);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); new LoginAWT(); }
        });
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnSubmit) {
            String name = txtName.getText().trim();
            String phone = txtPhone.getText().trim();
            String pickup = txtPickup.getText().trim();
            String drop = txtDrop.getText().trim();
            String cab = cabType.getSelectedItem();

            if (name.isEmpty() || phone.isEmpty() || pickup.isEmpty() || drop.isEmpty()) {
                lblMsg.setText("Please fill all fields!");
                return;
            }

            if (!phone.matches("\\d{10}")) {
                lblMsg.setText("Phone must be 10 digits!");
                return;
            }

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "INSERT INTO bookings (username, name, phone, pickup, drop_location, cab_type) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, username);
                ps.setString(2, name);
                ps.setString(3, phone);
                ps.setString(4, pickup);
                ps.setString(5, drop);
                ps.setString(6, cab);
                ps.executeUpdate();

                lblMsg.setForeground(Color.GREEN);
                lblMsg.setText("Booking submitted successfully!");
                clearFields();
            } catch (SQLException ex) {
                lblMsg.setText("DB Error: " + ex.getMessage());
            }
        } else if (e.getSource() == btnClear) {
            clearFields();
        } else if (e.getSource() == btnLogout) {
            dispose();
            new LoginAWT();
        }
    }

    private void clearFields() {
        txtName.setText("");
        txtPhone.setText("");
        txtPickup.setText("");
        txtDrop.setText("");
        cabType.select(0);
    }
}

/* ---------------- ADMIN DASHBOARD ---------------- */
class AdminAWT extends Frame implements ActionListener {
    TextArea textArea;
    Button btnRefresh, btnLogout;

    public AdminAWT() {
        setTitle("Admin Dashboard - All Bookings");
        setSize(600, 500);
        setLayout(new BorderLayout());
        setLocationRelativeTo(null);
        setBackground(new Color(255, 248, 240));

        textArea = new TextArea();
        textArea.setEditable(false);
        add(textArea, BorderLayout.CENTER);

        Panel panel = new Panel();
        btnRefresh = new Button("Refresh");
        btnRefresh.addActionListener(this);
        panel.add(btnRefresh);

        btnLogout = new Button("Logout");
        btnLogout.addActionListener(this);
        panel.add(btnLogout);

        add(panel, BorderLayout.SOUTH);
        loadBookings();

        setVisible(true);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); new LoginAWT(); }
        });
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnRefresh) {
            loadBookings();
        } else if (e.getSource() == btnLogout) {
            dispose();
            new LoginAWT();
        }
    }

    private void loadBookings() {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM bookings ORDER BY booked_at DESC")) {

            StringBuilder sb = new StringBuilder();
            while (rs.next()) {
                sb.append("User: ").append(rs.getString("username"))
                  .append(" | Name: ").append(rs.getString("name"))
                  .append(" | Phone: ").append(rs.getString("phone"))
                  .append(" | From: ").append(rs.getString("pickup"))
                  .append(" | To: ").append(rs.getString("drop_location"))
                  .append(" | Cab: ").append(rs.getString("cab_type"))
                  .append(" | Time: ").append(rs.getTimestamp("booked_at"))
                  .append("\n");
            }
            textArea.setText(sb.length() > 0 ? sb.toString() : "No bookings found!");
        } catch (SQLException ex) {
            textArea.setText("DB Error: " + ex.getMessage());
        }
    }
}
