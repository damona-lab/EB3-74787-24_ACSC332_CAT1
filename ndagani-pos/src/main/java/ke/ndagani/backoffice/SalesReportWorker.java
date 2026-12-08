package ke.ndagani.backoffice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import ke.ndagani.dao.ProductDao;
import ke.ndagani.dao.SaleDao;
import ke.ndagani.model.Product;
import ke.ndagani.model.ReportRow;
import ke.ndagani.util.Money;

/**
 * Loads the daily sales report off the Event Dispatch Thread so the window never freezes.
 * doInBackground() queries one product at a time and calls publish(); process() (on the EDT) moves the
 * JProgressBar; done() (on the EDT) fills the report table.
 */
public class SalesReportWorker extends SwingWorker<List<ReportRow>, Integer> {
    private final ProductDao productDao;
    private final SaleDao saleDao;
    private final LocalDate date;
    private final JProgressBar bar;
    private final DefaultTableModel tableModel;
    private final JLabel totalLabel;
    private final JButton loadButton;
    private final Consumer<Exception> onError;

    public SalesReportWorker(ProductDao productDao, SaleDao saleDao, LocalDate date, JProgressBar bar,
                             DefaultTableModel tableModel, JLabel totalLabel, JButton loadButton,
                             Consumer<Exception> onError) {
        this.productDao = productDao;
        this.saleDao = saleDao;
        this.date = date;
        this.bar = bar;
        this.tableModel = tableModel;
        this.totalLabel = totalLabel;
        this.loadButton = loadButton;
        this.onError = onError;
        bar.setValue(0);
        loadButton.setEnabled(false);
    }

    @Override
    protected List<ReportRow> doInBackground() throws Exception {      // background thread
        List<Product> products = productDao.findAll();
        List<ReportRow> rows = new ArrayList<>();
        for (int i = 0; i < products.size(); i++) {
            rows.add(saleDao.dailyReportFor(date, products.get(i)));
            publish((i + 1) * 100 / products.size());
        }
        publish(100);
        return rows;
    }

    @Override
    protected void process(List<Integer> chunks) {                     // EDT
        if (!chunks.isEmpty()) {
            bar.setValue(chunks.get(chunks.size() - 1));
        }
    }

    @Override
    protected void done() {                                            // EDT
        loadButton.setEnabled(true);
        try {
            List<ReportRow> rows = get();
            tableModel.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            for (ReportRow r : rows) {
                tableModel.addRow(new Object[] {r.getProductName(), r.getCategory(), r.getQuantitySold(),
                        Money.format(r.getAmountEarned())});
                total = total.add(r.getAmountEarned());
            }
            bar.setValue(100);
            totalLabel.setText("Total earned on " + date + ": " + Money.format(total));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            totalLabel.setText("Report loading was interrupted.");
        } catch (ExecutionException e) {
            bar.setValue(0);
            totalLabel.setText("Could not load report for " + date + ".");
            onError.accept(e.getCause() instanceof Exception ? (Exception) e.getCause() : e);
        } catch (RuntimeException e) {
            bar.setValue(0);
            totalLabel.setText("Could not load report for " + date + ".");
            onError.accept(e);
        }
    }
}
