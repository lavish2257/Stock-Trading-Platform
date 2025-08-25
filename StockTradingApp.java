import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;

public class StockTradingApp extends JFrame {
    // --- Stock class ---
    static class Stock {
        String ticker, name;
        double price;

        Stock(String ticker, String name, double price) {
            this.ticker = ticker;
            this.name = name;
            this.price = price;
        }

        void updatePrice(double changePercent) {
            price += price * changePercent / 100;
        }

        public String toString() {
            return ticker + " - " + name + " : ₹" + String.format("%.2f", price);
        }
    }

    // --- Transaction class ---
    static class Transaction {
        String type;
        Stock stock;
        int quantity;
        Date date;

        Transaction(String type, Stock stock, int quantity) {
            this.type = type;
            this.stock = stock;
            this.quantity = quantity;
            this.date = new Date();
        }

        public String toString() {
            return type + " " + quantity + " of " + stock.ticker + " on " + date;
        }
    }

    // --- Portfolio class ---
    static class Portfolio {
        Map<String, Integer> holdings = new HashMap<>();
        List<Transaction> history = new ArrayList<>();
        double balance;

        Portfolio(double initialBalance) {
            this.balance = initialBalance;
        }

        void buy(Stock stock, int qty) {
            double cost = stock.price * qty;
            if (cost > balance) {
                JOptionPane.showMessageDialog(null, "❌ Not enough balance.");
                return;
            }
            balance -= cost;
            holdings.put(stock.ticker, holdings.getOrDefault(stock.ticker, 0) + qty);
            history.add(new Transaction("BUY", stock, qty));
        }

        void sell(Stock stock, int qty) {
            int owned = holdings.getOrDefault(stock.ticker, 0);
            if (qty > owned) {
                JOptionPane.showMessageDialog(null, "❌ Not enough shares to sell.");
                return;
            }
            balance += stock.price * qty;
            holdings.put(stock.ticker, owned - qty);
            history.add(new Transaction("SELL", stock, qty));
        }

        void saveToFile(String filename) throws IOException {
            BufferedWriter writer = new BufferedWriter(new FileWriter(filename));
            writer.write("Balance: ₹" + String.format("%.2f", balance) + "\n");
            for (Transaction t : history) writer.write(t + "\n");
            writer.close();
        }
    }

    // --- Market class ---
    static class Market {
        Map<String, Stock> stocks = new HashMap<>();

        Market() {
            stocks.put("TCS", new Stock("TCS", "Tata Consultancy", 3500));
            stocks.put("RELI", new Stock("RELI", "Reliance Industries", 2600));
            stocks.put("INFY", new Stock("INFY", "Infosys Ltd.", 1450));
            stocks.put("HDFC", new Stock("HDFC", "HDFC Bank", 1700));
            stocks.put("ZOMA", new Stock("ZOMA", "Zomato Ltd.", 120));
        }

        Collection<Stock> getAllStocks() {
            return stocks.values();
        }

        Stock getStock(String ticker) {
            return stocks.get(ticker);
        }

        void simulateMarketFluctuation() {
            Random rand = new Random();
            for (Stock s : stocks.values()) {
                double change = rand.nextDouble() * 4 - 2;
                s.updatePrice(change);
            }
        }
    }

    // --- GUI Components ---
    private final Market market = new Market();
    private final Portfolio portfolio = new Portfolio(100000);
    private final JTable stockTable;
    private final JTextArea portfolioArea;

    public StockTradingApp() {
        setTitle("📊 Stock Trading Platform");
        setSize(800, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Table setup
        String[] columns = {"Ticker", "Name", "Price"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        stockTable = new JTable(model);
        refreshMarketTable(model);

        // Buttons
        JButton buyBtn = new JButton("Buy");
        JButton sellBtn = new JButton("Sell");
        JButton refreshBtn = new JButton("Refresh Market");
        JButton saveBtn = new JButton("Save Portfolio");

        buyBtn.addActionListener(e -> handleTrade("BUY"));
        sellBtn.addActionListener(e -> handleTrade("SELL"));
        refreshBtn.addActionListener(e -> {
            market.simulateMarketFluctuation();
            refreshMarketTable(model);
            updatePortfolioDisplay();
        });
        saveBtn.addActionListener(e -> {
            try {
                portfolio.saveToFile("portfolio.txt");
                JOptionPane.showMessageDialog(this, "✅ Portfolio saved.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "❌ Error saving portfolio.");
            }
        });

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(buyBtn);
        buttonPanel.add(sellBtn);
        buttonPanel.add(refreshBtn);
        buttonPanel.add(saveBtn);

        portfolioArea = new JTextArea(10, 30);
        portfolioArea.setEditable(false);
        updatePortfolioDisplay();

        add(new JScrollPane(stockTable), BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
        add(new JScrollPane(portfolioArea), BorderLayout.EAST);

        setVisible(true);
    }

    private void handleTrade(String type) {
        int row = stockTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "⚠️ Select a stock first.");
            return;
        }

        String ticker = (String) stockTable.getValueAt(row, 0);
        Stock stock = market.getStock(ticker);
        if (stock == null) return;

        String qtyStr = JOptionPane.showInputDialog(this, "Enter quantity:");
        if (qtyStr == null || qtyStr.isEmpty()) return;

        try {
            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) throw new NumberFormatException();

            if (type.equals("BUY")) portfolio.buy(stock, qty);
            else portfolio.sell(stock, qty);

            updatePortfolioDisplay();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "❌ Invalid quantity.");
        }
    }

    private void refreshMarketTable(DefaultTableModel model) {
        model.setRowCount(0);
        for (Stock s : market.getAllStocks()) {
            model.addRow(new Object[]{s.ticker, s.name, String.format("₹%.2f", s.price)});
        }
    }

    private void updatePortfolioDisplay() {
        StringBuilder sb = new StringBuilder();
        sb.append("💼 Portfolio:\n");
        for (String ticker : portfolio.holdings.keySet()) {
            int qty = portfolio.holdings.get(ticker);
            Stock stock = market.getStock(ticker);
            if (stock != null) {
                double value = qty * stock.price;
                sb.append(ticker).append(": ").append(qty).append(" shares (₹")
                  .append(String.format("%.2f", value)).append(")\n");
            }
        }
        sb.append("💰 Balance: ₹").append(String.format("%.2f", portfolio.balance));
        portfolioArea.setText(sb.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(StockTradingApp::new);
    }
}
