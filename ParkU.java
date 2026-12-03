import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class ParkException extends Exception {
    public ParkException(String msg) {
        super(msg);
    }
}

class Spot {
    final int num;
    final String id;
    String owner = null;   // username who booked it (null = free)
    String plate = "";

    Spot(int num) {
        this.num = num;
        this.id = "A" + num;
    }

    boolean isBooked() {
        return owner != null;
    }

    void book(String owner, String plate) throws ParkException {
        if (isBooked()) throw new ParkException("Slot " + id + " is already booked.");
        if (plate == null || plate.trim().isEmpty()) throw new ParkException("Enter a number plate.");
        String clean = plate.trim().toUpperCase();
        if (clean.length() > 5) throw new ParkException("Number plate max limit is 5 characters.");
        this.owner = owner;
        this.plate = clean;
    }

    void clear() {
        owner = null;
        plate = "";
    }
}

public class ParkU extends JFrame {
    private static final int TOTAL = 48;
    private static final String USERS_FILE = "users.txt";
    private static final String BOOKINGS_FILE = "bookings.txt";

    private static final Map<String, String> users = new HashMap<>();   // username -> password
    private static final List<Spot> spots = new ArrayList<>();

    private final List<JLabel> boardCells = new ArrayList<>();
    private final String user;
    private JLabel freeLbl, takenLbl, mineLbl;

    // ---------------------------------------------------------------- main window

    public ParkU(String user) {
        super("ParkU - Parking Booking System");
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 740);
        setLocationRelativeTo(null);
        buildUI();
        refresh();
        setVisible(true);
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(new Color(240, 244, 248));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        // top: title + welcome + cards
        JPanel head = new JPanel(new GridLayout(2, 1, 0, 2));
        head.setOpaque(false);
        JLabel title = new JLabel("ParkU - Parking Reservation");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(new Color(25, 48, 82));
        JLabel welcome = new JLabel("Logged in as: " + user);
        welcome.setFont(new Font("Arial", Font.BOLD, 14));
        welcome.setForeground(new Color(0, 115, 165));
        head.add(title);
        head.add(welcome);

        JPanel cards = new JPanel(new GridLayout(1, 3, 10, 0));
        cards.setOpaque(false);
        freeLbl = makeCard(cards, "AVAILABLE", new Color(22, 150, 75));
        takenLbl = makeCard(cards, "BOOKED", new Color(205, 55, 55));
        mineLbl = makeCard(cards, "YOUR SLOT", new Color(45, 85, 145));

        JPanel top = new JPanel(new BorderLayout(12, 8));
        top.setOpaque(false);
        top.add(head, BorderLayout.WEST);
        top.add(cards, BorderLayout.EAST);

        // left: buttons
        JPanel side = new JPanel(new GridLayout(6, 1, 0, 12));
        side.setPreferredSize(new Dimension(280, 0));
        side.setBackground(Color.WHITE);
        side.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 210, 222), 2),
            BorderFactory.createEmptyBorder(14, 14, 14, 14)));

        JLabel menuTitle = new JLabel("PARKING MENU", JLabel.CENTER);
        menuTitle.setFont(new Font("Arial", Font.BOLD, 18));
        menuTitle.setForeground(new Color(25, 48, 82));
        side.add(menuTitle);

        addBtn(side, "Book a Parking Lot", new Color(22, 150, 75), Color.WHITE, e -> bookSlot());
        addBtn(side, "Cancel Your Booking", new Color(225, 120, 30), Color.WHITE, e -> cancelBooking());
        addBtn(side, "Log Out", new Color(240, 244, 248), Color.BLACK, e -> logout());
        addBtn(side, "Exit", new Color(205, 55, 55), Color.WHITE, e -> System.exit(0));

        // center: map image + status board
        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0));
        center.setOpaque(false);

        JPanel imgBox = new JPanel(new BorderLayout());
        imgBox.setBackground(Color.WHITE);
        imgBox.setBorder(BorderFactory.createTitledBorder("Parking Lot Reference Map (Slots 1 - 48)"));
        imgBox.add(new ImageView(), BorderLayout.CENTER);

        JPanel board = new JPanel(new GridLayout(12, 4, 6, 6));
        board.setBackground(Color.WHITE);
        board.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Live Slot Status Board"),
            BorderFactory.createEmptyBorder(8, 8, 8, 8)));

        for (Spot s : spots) {
            JLabel cell = new JLabel(s.id, JLabel.CENTER);
            cell.setOpaque(true);
            cell.setFont(new Font("Arial", Font.BOLD, 12));
            cell.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
            boardCells.add(cell);
            board.add(cell);
        }

        center.add(imgBox);
        center.add(board);

        JLabel legend = new JLabel(
            "Green = Available  |  Red = Booked by others  |  Blue = Your slot  |  One slot per user  |  Plate: max 5 characters",
            JLabel.CENTER);

        root.add(top, BorderLayout.NORTH);
        root.add(side, BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);
        root.add(legend, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addBtn(JPanel p, String text, Color bg, Color fg, java.awt.event.ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(new Font("Arial", Font.BOLD, 14));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.addActionListener(al);
        p.add(b);
    }

    private JLabel makeCard(JPanel parent, String title, Color c) {
        JPanel card = new JPanel(new GridLayout(2, 1));
        card.setBackground(Color.WHITE);
        card.setPreferredSize(new Dimension(115, 56));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(c, 2),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        JLabel t = new JLabel(title, JLabel.CENTER);
        t.setFont(new Font("Arial", Font.BOLD, 11));
        JLabel v = new JLabel("0", JLabel.CENTER);
        v.setFont(new Font("Arial", Font.BOLD, 18));
        v.setForeground(c);
        card.add(t);
        card.add(v);
        parent.add(card);
        return v;
    }

    // ---------------------------------------------------------------- actions

    private Spot myBooking() {
        for (Spot s : spots) {
            if (user.equals(s.owner)) return s;
        }
        return null;
    }

    private void bookSlot() {
        try {
            Spot mine = myBooking();
            if (mine != null) {
                throw new ParkException("You already have slot " + mine.id + ". Cancel it first to book another.");
            }

            String in = JOptionPane.showInputDialog(this, "Enter slot number to BOOK (1-" + TOTAL + "):");
            if (in == null) return;                      // cancelled
            int n = Integer.parseInt(in.trim());
            if (n < 1 || n > TOTAL) throw new ParkException("Enter a slot number from 1 to " + TOTAL + ".");

            Spot s = spots.get(n - 1);
            if (s.isBooked()) throw new ParkException("Slot " + s.id + " is already booked.");

            String plate = JOptionPane.showInputDialog(this, "Enter number plate (max 5 characters):");
            if (plate == null) return;

            s.book(user, plate);
            saveBookings();
            refresh();
            JOptionPane.showMessageDialog(this, "Slot " + s.id + " booked for " + s.plate + ".");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter digits only.", "Error", JOptionPane.WARNING_MESSAGE);
        } catch (ParkException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cancelBooking() {
        Spot mine = myBooking();
        if (mine == null) {
            JOptionPane.showMessageDialog(this, "You don't have a booking.");
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Cancel your booking for slot " + mine.id + "?",
            "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        mine.clear();
        saveBookings();
        refresh();
        JOptionPane.showMessageDialog(this, "Your booking has been cancelled.");
    }

    private void logout() {
        dispose();
        start();
    }

    private void refresh() {
        int taken = 0;
        String mineId = "None";
        for (int i = 0; i < TOTAL; i++) {
            Spot s = spots.get(i);
            JLabel cell = boardCells.get(i);
            if (!s.isBooked()) {
                cell.setText(s.id + ": AVAILABLE");
                cell.setBackground(new Color(228, 248, 235));
                cell.setForeground(new Color(20, 120, 60));
            } else if (user.equals(s.owner)) {
                taken++;
                mineId = s.id;
                cell.setText(s.id + ": YOURS (" + s.plate + ")");
                cell.setBackground(new Color(220, 235, 255));
                cell.setForeground(new Color(30, 80, 160));
            } else {
                taken++;
                cell.setText(s.id + ": BOOKED");
                cell.setBackground(new Color(255, 225, 225));
                cell.setForeground(new Color(180, 30, 30));
            }
        }
        freeLbl.setText(String.valueOf(TOTAL - taken));
        takenLbl.setText(String.valueOf(taken));
        mineLbl.setText(mineId);
    }

    // ---------------------------------------------------------------- login / register

    private static String loginScreen() {
        JTextField userField = new JTextField(15);
        JPasswordField passField = new JPasswordField(15);

        JPanel panel = new JPanel(new GridLayout(4, 1, 4, 4));
        panel.add(new JLabel("Username:"));
        panel.add(userField);
        panel.add(new JLabel("Password:"));
        panel.add(passField);

        String[] options = {"Login", "Register", "Exit"};

        while (true) {
            int choice = JOptionPane.showOptionDialog(null, panel, "ParkU - Login",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);

            if (choice != 0 && choice != 1) return null;   // Exit or closed

            String u = userField.getText().trim();
            String p = new String(passField.getPassword());

            if (u.isEmpty() || p.isEmpty() || u.contains("|") || p.contains("|")) {
                JOptionPane.showMessageDialog(null, "Enter a username and password (no '|' character).");
                continue;
            }

            if (choice == 0) {                              // login
                if (p.equals(users.get(u))) return u;
                JOptionPane.showMessageDialog(null, "Wrong username or password.", "Login Failed",
                    JOptionPane.ERROR_MESSAGE);
            } else {                                        // register
                if (users.containsKey(u)) {
                    JOptionPane.showMessageDialog(null, "That username is already taken.");
                } else {
                    users.put(u, p);
                    saveUsers();
                    JOptionPane.showMessageDialog(null, "Account created! You can now log in.");
                }
            }
        }
    }

    // ---------------------------------------------------------------- files

    private static void saveUsers() {
        try (PrintWriter out = new PrintWriter(new FileWriter(USERS_FILE))) {
            for (Map.Entry<String, String> e : users.entrySet()) {
                out.println(e.getKey() + "|" + e.getValue());
            }
        } catch (IOException ignored) {}
    }

    private static void loadUsers() {
        File f = new File(USERS_FILE);
        if (!f.exists()) return;
        try (BufferedReader in = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\\|");
                if (p.length == 2) users.put(p[0], p[1]);
            }
        } catch (IOException ignored) {}
    }

    private static void saveBookings() {
        try (PrintWriter out = new PrintWriter(new FileWriter(BOOKINGS_FILE))) {
            for (Spot s : spots) {
                if (s.isBooked()) out.println(s.num + "|" + s.owner + "|" + s.plate);
            }
        } catch (IOException ignored) {}
    }

    private static void loadBookings() {
        File f = new File(BOOKINGS_FILE);
        if (!f.exists()) return;
        try (BufferedReader in = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\\|");
                if (p.length == 3) {
                    int idx = Integer.parseInt(p[0]) - 1;
                    spots.get(idx).book(p[1], p[2]);
                }
            }
        } catch (Exception ignored) {}
    }

    // ---------------------------------------------------------------- map image

    private static class ImageView extends JPanel {
        private BufferedImage img;

        ImageView() {
            setBackground(Color.WHITE);
            try {
                File f = new File("parking_lot.jpg");
                if (!f.exists()) f = new File("parking_lot.png");
                img = ImageIO.read(f);
            } catch (Exception ignored) {}
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (img == null) {
                g.drawString("Missing parking_lot.jpg or parking_lot.png", 20, 30);
                return;
            }
            double scale = Math.min((getWidth() - 16) / (double) img.getWidth(),
                                    (getHeight() - 16) / (double) img.getHeight());
            int w = (int) (img.getWidth() * scale), h = (int) (img.getHeight() * scale);
            g.drawImage(img, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
        }
    }

    // ---------------------------------------------------------------- start

    private static void start() {
        String u = loginScreen();
        if (u == null) System.exit(0);
        new ParkU(u);
    }

    public static void main(String[] args) {
        for (int i = 1; i <= TOTAL; i++) spots.add(new Spot(i));
        loadUsers();
        loadBookings();
        SwingUtilities.invokeLater(ParkU::start);
    }
}