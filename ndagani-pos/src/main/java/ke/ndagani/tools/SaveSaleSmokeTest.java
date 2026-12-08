package ke.ndagani.tools;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import ke.ndagani.dao.InsufficientStockException;
import ke.ndagani.dao.JdbcProductDao;
import ke.ndagani.dao.JdbcSaleDao;
import ke.ndagani.dao.JdbcUserDao;
import ke.ndagani.dao.ProductDao;
import ke.ndagani.dao.SaleDao;
import ke.ndagani.model.PaymentMethod;
import ke.ndagani.model.Product;
import ke.ndagani.model.Sale;
import ke.ndagani.model.SaleItem;
import ke.ndagani.model.User;

/**
 * Plain main method that tests saveSale() before any screen exists (build step 2) and shows the rollback.
 * Run: mvn exec:java -Dexec.mainClass=ke.ndagani.tools.SaveSaleSmokeTest
 */
public class SaveSaleSmokeTest {
    public static void main(String[] args) throws Exception {
        ProductDao products = new JdbcProductDao();
        SaleDao sales = new JdbcSaleDao();
        User cashier = new JdbcUserDao().findByUsername("cashier1").orElseThrow();
        Product maize = products.findById(1).orElseThrow();
        Product dap = products.findById(6).orElseThrow();
        boolean ok = true;

        // 1. A normal sale commits: sale row + items + stock reduced.
        int salesBefore = sales.countSales();
        int maizeBefore = maize.getStock();
        Sale sale = new Sale(cashier.getUserId(), LocalDateTime.now(), PaymentMethod.CASH, null,
                maize.getUnitPrice().multiply(BigDecimal.valueOf(2)));
        int id = sales.saveSale(sale, List.of(new SaleItem(1, 2, maize.getUnitPrice().multiply(BigDecimal.valueOf(2)))));
        int maizeAfter = products.findById(1).orElseThrow().getStock();
        System.out.println("1. Normal sale #" + id + ": maize stock " + maizeBefore + " -> " + maizeAfter);
        ok &= maizeAfter == maizeBefore - 2 && sales.countSales() == salesBefore + 1;

        // 2. Second line oversells DAP -> whole transaction must roll back, INCLUDING the maize line.
        int salesMid = sales.countSales();
        int dapQty = dap.getStock() + 6;
        Sale bad = new Sale(cashier.getUserId(), LocalDateTime.now(), PaymentMethod.CASH, null, BigDecimal.TEN);
        try {
            sales.saveSale(bad, List.of(new SaleItem(1, 1, maize.getUnitPrice()),
                    new SaleItem(6, dapQty, dap.getUnitPrice().multiply(BigDecimal.valueOf(dapQty)))));
            System.out.println("2. FAIL - oversell was accepted");
            ok = false;
        } catch (InsufficientStockException e) {
            System.out.println("2. Oversell rejected: " + e.getMessage());
            boolean maizeRestored = products.findById(1).orElseThrow().getStock() == maizeAfter;
            boolean noSaleRow = sales.countSales() == salesMid;
            System.out.println("   maize stock untouched: " + maizeRestored + ", no sale row left behind: " + noSaleRow);
            ok &= maizeRestored && noSaleRow;
        }
        System.out.println(ok ? "ALL CHECKS PASSED" : "SOME CHECKS FAILED");
        System.out.println("(Re-run schema.sql to reset the sample data.)");
    }
}
