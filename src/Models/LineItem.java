package Models;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Renglon de una venta o compra: producto, cantidad y precio unitario.
 */
public class LineItem {

    private final int productId;
    private final String productName;
    private final int quantity;
    private final BigDecimal price;

    public LineItem(int productId, String productName, int quantity, BigDecimal price) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.price = price.setScale(2, RoundingMode.HALF_UP);
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getSubtotal() {
        return price.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
