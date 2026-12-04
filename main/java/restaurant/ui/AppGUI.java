package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AppGUI extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color PAPER = new Color(250, 249, 246);
    private static final Color INK = new Color(17, 17, 17);
    private static final Color PINE = new Color(27, 77, 58);
    private static final Color HAIRLINE = new Color(226, 223, 216);
    private static final Color FIELD = Color.WHITE;
    private static final Color MINT = new Color(229, 239, 232);
    private static final Color MUTED = new Color(78, 89, 82);
    private static final Color SAGE = new Color(234, 241, 231);
    private static final Color ROAD = new Color(87, 133, 109);
    private static final Color LIME = new Color(221, 237, 165);
    private static final Color CARD = new Color(248, 249, 246);
    private static final String[] MODES = {
        "Health inspection", "Restaurant info", "Browse neighborhood",
        "Filter by cuisine", "Top rated by cuisine"
    };
    private static final String[] HINTS = {
        "Look up a restaurant’s food safety inspection record.",
        "See a restaurant’s review rating, price level, and inspection grade.",
        "Browse all restaurants in a neighborhood.",
        "Find restaurants serving a specific cuisine in a neighborhood.",
        "See the highest-rated restaurants in each cuisine, including ties."
    };

    private final Font display;
    private final Font text;
    private final Font textBold;

    private transient RestaurantProcessor processor;
    private int mode = 1;
    private int searchVersion;
    private String loadError;

    private JTextField queryField;
    private JTextField cuisineField;
    private JLabel queryLabel;
    private JLabel cuisineLabel;
    private JLabel sectionTitle;
    private JLabel sectionHint;
    private JLabel status;
    private JButton searchButton;
    private final JToggleButton[] navigation = new JToggleButton[MODES.length];
    private JPanel results;
    private JPanel header;
    private JPanel resultDeck;
    private JLabel emptyTitle;
    private JLabel emptyHint;
    private JButton example;
    private JScrollPane scroller;

    public AppGUI() {
        display = font(new String[]{"Georgia", "Iowan Old Style"}, Font.SERIF, 42f);
        text = font(new String[]{"Avenir Next", "Helvetica Neue", "Helvetica"}, Font.SANS_SERIF, 15f);
        textBold = text.deriveFont(Font.BOLD, 17f);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AppGUI().open());
    }

    private void open() {
        JFrame frame = new JFrame("SQUAD Final Project");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(build());
        frame.getRootPane().setDefaultButton(searchButton);
        frame.setMinimumSize(new Dimension(810, 560));
        frame.setSize(1100, 780);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        frame.toFront();
        loadData();
    }

    private JPanel build() {
        setLayout(new BorderLayout(0, 24));
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(20, 26, 22, 26));

        JLabel eyebrow = label("NYC  /  RESTAURANT GUIDE", text.deriveFont(Font.BOLD, 11f), PINE);
        JLabel title = label("SQUAD Final Project", display, INK);
        JLabel subtitle = label("Ethan Rhee & Justin Hou - COMS3107 Fall 2026", text.deriveFont(14f), MUTED);

        header.add(eyebrow);
        header.add(Box.createVerticalStrut(8));
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(subtitle);

        JPanel workspace = new JPanel(new BorderLayout(16, 0));
        workspace.setOpaque(false);
        workspace.add(navigation(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout(0, 16));
        main.setBackground(FIELD);
        main.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(HAIRLINE, 1, true),
                BorderFactory.createEmptyBorder(20, 22, 18, 22)));
        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        sectionTitle = label("", display.deriveFont(27f), INK);
        sectionHint = label("", text.deriveFont(13f), MUTED);
        status = label(" ", text.deriveFont(13f), PINE);
        status.getAccessibleContext().setAccessibleName("Search status");
        controls.add(sectionTitle);
        controls.add(Box.createVerticalStrut(4));
        controls.add(sectionHint);
        controls.add(Box.createVerticalStrut(18));
        controls.add(form());
        controls.add(Box.createVerticalStrut(13));
        controls.add(status);

        results = new JPanel();
        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        results.setBackground(FIELD);
        results.setAlignmentX(0f);

        scroller = new JScrollPane(results);
        scroller.setBorder(null);
        scroller.setOpaque(false);
        scroller.getViewport().setBackground(FIELD);
        scroller.getViewport().setOpaque(true);
        scroller.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.getVerticalScrollBar().setUnitIncrement(20);

        resultDeck = new JPanel(new CardLayout());
        resultDeck.setOpaque(false);
        resultDeck.add(emptyState(), "empty");
        resultDeck.add(scroller, "results");
        main.add(controls, BorderLayout.NORTH);
        main.add(resultDeck, BorderLayout.CENTER);
        workspace.add(main, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(workspace, BorderLayout.CENTER);
        setMode(mode);
        return this;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (header == null || header.getWidth() == 0) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(SAGE);
            g.fillRoundRect(header.getX(), header.getY(), header.getWidth(), header.getHeight(), 26, 26);

            int width = Math.min(290, header.getWidth() - 478);
            if (width < 92) {
                return;
            }
            int height = header.getHeight() - 20;
            g.translate(header.getX() + header.getWidth() - width - 10, header.getY() + 10);
            var tile = new java.awt.geom.RoundRectangle2D.Float(0, 0, width, height, 20, 20);
            g.setColor(PINE);
            g.fill(tile);
            g.clip(tile);

            // A stylized neighborhood grid, drawn locally with no image assets.
            g.setColor(ROAD);
            g.setStroke(new BasicStroke(1.25f));
            for (int x = -80; x < width + 60; x += 22) {
                g.drawLine(x, 0, x + 64, height);
            }
            for (int y = -50; y < height + 75; y += 17) {
                g.drawLine(0, y, width, y - width / 3);
            }
            int pinX = width * 2 / 3;
            int pinY = height / 2 - 7;
            g.setColor(LIME);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D route = new Path2D.Double();
            route.moveTo(width / 7.0, height * .77);
            route.lineTo(width * .36, height * .67);
            route.lineTo(width * .30, height * .46);
            route.lineTo(pinX, pinY + 16);
            g.draw(route);
            g.fillOval(width / 7 - 3, (int) (height * .77) - 3, 6, 6);
            Path2D pin = new Path2D.Double();
            pin.moveTo(pinX, pinY + 17);
            pin.curveTo(pinX - 18, pinY, pinX - 17, pinY - 17, pinX, pinY - 17);
            pin.curveTo(pinX + 17, pinY - 17, pinX + 18, pinY, pinX, pinY + 17);
            g.fill(pin);
            g.setColor(PINE);
            g.fillOval(pinX - 4, pinY - 9, 8, 8);
        } finally {
            g.dispose();
        }
    }

    private JPanel navigation() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setOpaque(false);
        JLabel heading = label("EXPLORE", text.deriveFont(Font.BOLD, 11f), MUTED);
        heading.setBorder(BorderFactory.createEmptyBorder(8, 10, 12, 0));
        sidebar.add(heading, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 6));
        buttons.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < MODES.length; i++) {
            int target = i;
            JToggleButton button = modeButton(MODES[i]);
            button.addActionListener(e -> {
                if (mode != target) {
                    setMode(target);
                }
            });
            navigation[i] = button;
            group.add(button);
            buttons.add(button);
        }
        JPanel rail = new JPanel(new BorderLayout());
        rail.setOpaque(false);
        rail.add(buttons, BorderLayout.NORTH);
        sidebar.add(rail, BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel emptyState() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(HAIRLINE, 1, true),
                BorderFactory.createEmptyBorder(22, 22, 22, 22)));
        emptyTitle = label("", display.deriveFont(21f), INK);
        emptyHint = label("", text.deriveFont(13f), MUTED);
        example = new JButton();
        example.setUI(new BasicButtonUI());
        example.setForeground(PINE);
        example.setBackground(MINT);
        example.setFont(text.deriveFont(Font.BOLD, 13f));
        example.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        example.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        example.setAlignmentX(0f);
        example.addActionListener(e -> {
            queryField.setText(mode < 2 ? "Morris Park Bake Shop" : "Southeast Bronx");
            if (mode == 3) {
                cuisineField.setText("Bakery Products/Desserts");
            }
            runSearch();
        });
        card.add(emptyTitle);
        card.add(Box.createVerticalStrut(6));
        card.add(emptyHint);
        card.add(Box.createVerticalStrut(14));
        card.add(example);
        wrapper.add(card, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel form() {
        queryField = field();
        cuisineField = field();

        searchButton = new JButton("Search");
        searchButton.setUI(new BasicButtonUI());
        searchButton.setFont(text.deriveFont(Font.BOLD, 14f));
        searchButton.setForeground(Color.WHITE);
        searchButton.setBackground(PINE);
        searchButton.setOpaque(true);
        searchButton.setBorderPainted(false);
        searchButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        searchButton.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));
        searchButton.setEnabled(false);
        searchButton.addActionListener(e -> runSearch());

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setAlignmentX(0f);
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(0, 0, 6, 12);
        g.gridx = 0;
        queryLabel = caption("");
        queryLabel.setLabelFor(queryField);
        panel.add(queryLabel, g);
        g.gridx = 1;
        cuisineLabel = caption("Cuisine");
        cuisineLabel.setLabelFor(cuisineField);
        panel.add(cuisineLabel, g);

        g.gridy = 1;
        g.insets = new Insets(0, 0, 0, 12);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.gridx = 0;
        panel.add(queryField, g);
        g.gridx = 1;
        panel.add(cuisineField, g);

        g.gridx = 2;
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
        g.insets = new Insets(0, 0, 0, 0);
        g.anchor = GridBagConstraints.SOUTH;
        panel.add(searchButton, g);
        return panel;
    }

    private void setMode(int selected) {
        if ((mode < 2) != (selected < 2)) {
            queryField.setText("");
        }
        mode = selected;
        searchVersion++;
        navigation[mode].setSelected(true);
        for (int i = 0; i < navigation.length; i++) {
            styleMode(navigation[i], i == mode);
        }
        sectionTitle.setText(MODES[mode]);
        sectionHint.setText(HINTS[mode]);
        queryLabel.setText(mode < 2 ? "Restaurant name" : "Neighborhood");
        queryField.getAccessibleContext().setAccessibleName(queryLabel.getText());
        boolean cuisine = mode == 3;
        cuisineLabel.setVisible(cuisine);
        cuisineField.setVisible(cuisine);
        searchButton.setEnabled(processor != null);
        showMessage(processor != null ? " " : loadError == null ? "Loading restaurant data…" : loadError);
    }

    private void loadData() {
        searchButton.setEnabled(false);
        CompletableFuture.supplyAsync(() -> new RestaurantProcessor(
                new RatingReader("ratings.csv"), new InspectionReader("inspections.csv"),
                new ZipCodeReader("nyc-zip-codes.csv")))
                .whenComplete((loaded, error) -> SwingUtilities.invokeLater(() -> {
                    if (error != null) {
                        loadError = "Could not load restaurant data. Run AppGUI from the project folder.";
                        showMessage(loadError);
                        status.setToolTipText(cause(error));
                        return;
                    }
                    processor = loaded;
                    searchButton.setEnabled(true);
                    showMessage(" ");
                    queryField.requestFocusInWindow();
                }));
    }

    private void runSearch() {
        if (!searchButton.isEnabled()) {
            return;
        }
        String query = queryField.getText().trim();
        String cuisine = cuisineField.getText().trim();
        int selected = mode;
        if (query.isBlank() || (selected == 3 && cuisine.isBlank())) {
            boolean missingQuery = query.isBlank();
            showMessage(missingQuery
                    ? (selected < 2 ? "Enter a restaurant name." : "Enter a neighborhood.")
                    : "Enter a cuisine.");
            (missingQuery ? queryField : cuisineField).requestFocusInWindow();
            return;
        }
        int version = ++searchVersion;
        showMessage("Searching…");
        searchButton.setEnabled(false);
        if (selected == 0) {
            CompletableFuture.supplyAsync(() -> processor.getInspectionForRestaurant(query))
                    .whenComplete((found, error) -> SwingUtilities.invokeLater(() -> {
                        if (!finishSearch(version, error)) {
                            return;
                        }
                        found.ifPresentOrElse(this::showInspection, () -> showMessage("No data found"));
                    }));
            return;
        }
        CompletableFuture.supplyAsync(() -> findSummaries(selected, query, cuisine))
                .whenComplete((found, error) -> SwingUtilities.invokeLater(() -> {
                    if (!finishSearch(version, error)) {
                        return;
                    }
                    if (found.isEmpty()) {
                        showMessage(selected < 3 ? "No data found" : "No restaurants found");
                    } else {
                        showSummaries(found);
                    }
                }));
    }

    private List<RestaurantSummary> findSummaries(int selected, String query, String cuisine) {
        switch (selected) {
            case 1: return processor.getRestaurantInfo(query).map(List::of).orElseGet(List::of);
            case 2: return processor.getRestaurantsInNeighborhood(query);
            case 3: return processor.getRestaurantsInCuisine(query, cuisine);
            case 4: return processor.getHighestRatedByCuisine(query);
            default: throw new IllegalArgumentException("Invalid selection");
        }
    }

    private boolean finishSearch(int version, Throwable error) {
        if (version != searchVersion) {
            return false;
        }
        searchButton.setEnabled(true);
        if (error != null) {
            showMessage(cause(error));
            return false;
        }
        return true;
    }

    private void showSummaries(List<RestaurantSummary> found) {
        results.removeAll();
        status.setText(found.size() == 1 ? "1 result" : found.size() + " results");
        boolean first = true;
        for (RestaurantSummary summary : found) {
            if (!first) {
                results.add(Box.createVerticalStrut(9));
            }
            results.add(detailBlock(summary.restaurant,
                    textOf(summary.street) + "  ·  ZIP " + textOf(summary.zip),
                    textOf(summary.cuisine) + "  ·  Review rating: " + textOf(summary.rating)
                            + "  ·  Price level: " + textOf(summary.priceLevel),
                    "Inspection grade: " + textOf(summary.inspectionGrade)
                            + "  ·  Inspection score: " + textOf(summary.inspectionScore)));
            first = false;
        }
        showResultCard("results");
        refreshResults();
    }

    private void showMessage(String message) {
        results.removeAll();
        boolean idle = message.isBlank();
        boolean noMatch = "No data found".equals(message) || "No restaurants found".equals(message);
        boolean canTry = processor != null && (idle || noMatch);
        status.setText(idle || noMatch ? " " : message);
        emptyTitle.setText(idle ? (mode < 2 ? "Find a restaurant" : "Explore a neighborhood")
                : noMatch ? message : " ");
        emptyHint.setText(idle ? "Start with an example or enter your own search above."
                : noMatch ? "Check the spelling or try a different search." : " ");
        example.setText(mode < 2 ? "Try Morris Park Bake Shop"
                : mode == 3 ? "Try Southeast Bronx · Bakeries" : "Try Southeast Bronx");
        example.setVisible(canTry);
        showResultCard(idle || noMatch ? "empty" : "results");
        refreshResults();
    }

    private void showResultCard(String card) {
        ((CardLayout) resultDeck.getLayout()).show(resultDeck, card);
    }

    private void showInspection(Inspection inspection) {
        results.removeAll();
        status.setText("1 result");
        results.add(detailBlock(inspection.restaurant,
                textOf(inspection.street) + "  ·  " + textOf(inspection.borough)
                        + "  ·  ZIP " + textOf(inspection.zip),
                "Grade: " + textOf(inspection.grade) + "  ·  Score: " + textOf(inspection.score)
                        + "  ·  Grade date: " + textOf(inspection.gradeDate),
                "Critical flag: " + textOf(inspection.flag),
                "Violation: " + textOf(inspection.violation)));
        showResultCard("results");
        refreshResults();
    }

    private JPanel detailBlock(String title, String... lines) {
        JPanel block = new JPanel();
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setBackground(CARD);
        block.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(HAIRLINE, 1, true),
                BorderFactory.createEmptyBorder(13, 15, 13, 15)));
        block.setAlignmentX(0f);
        JLabel name = wrapped(textOf(title), textBold, INK);
        block.add(name);
        for (String line : lines) {
            JLabel detail = wrapped(line, text.deriveFont(13f), MUTED);
            detail.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
            block.add(detail);
        }
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, block.getPreferredSize().height));
        return block;
    }

    private JLabel wrapped(String value, Font font, Color color) {
        // Bound each row to the minimum window's result column so long CSV values
        // stay readable even when the window is narrowed after a search.
        return label("<html><body style='width:380px'>" + escape(value) + "</body></html>", font, color);
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void refreshResults() {
        results.revalidate();
        results.repaint();
        SwingUtilities.invokeLater(() -> scroller.getVerticalScrollBar().setValue(0));
    }

    private JTextField field() {
        JTextField input = new JTextField(10);
        input.setFont(text);
        input.setForeground(INK);
        input.setBackground(FIELD);
        input.setCaretColor(PINE);
        input.setOpaque(true);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(HAIRLINE),
                BorderFactory.createEmptyBorder(9, 10, 9, 10)));
        return input;
    }

    private JToggleButton modeButton(String title) {
        JToggleButton button = new JToggleButton(title);
        button.setUI(new BasicButtonUI());
        button.setFont(text.deriveFont(15f));
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setHorizontalAlignment(JToggleButton.LEFT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void styleMode(JToggleButton button, boolean active) {
        button.setForeground(active ? PINE : INK);
        button.setBackground(active ? MINT : PAPER);
        button.setFont(text.deriveFont(active ? Font.BOLD : Font.PLAIN, 14f));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 2, 0, 0, active ? PINE : PAPER),
                BorderFactory.createEmptyBorder(12, 12, 12, 17)));
    }

    private JLabel caption(String value) {
        return label(value, text.deriveFont(13f), INK);
    }

    private JLabel label(String value, Font font, Color color) {
        JLabel item = new JLabel(value);
        item.setFont(font);
        item.setForeground(color);
        item.setAlignmentX(0f);
        return item;
    }

    private static String textOf(String value) {
        return value == null || value.isBlank() ? "N/A" : value;
    }

    private static String cause(Throwable error) {
        Throwable source = error.getCause() == null ? error : error.getCause();
        return source.getMessage() == null ? "Something went wrong. Please try again." : source.getMessage();
    }

    private static Font font(String[] names, String fallback, float size) {
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String name : names) {
            for (String family : installed) {
                if (family.equalsIgnoreCase(name)) {
                    return new Font(family, Font.PLAIN, (int) size).deriveFont(size);
                }
            }
        }
        return new Font(fallback, Font.PLAIN, (int) size).deriveFont(size);
    }
}
