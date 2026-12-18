package Models;

import java.math.BigDecimal;

public class Product {

    public int id;
    public String barcode;
    public String name;
    public int categoryId;
    public String categoryName;
    public BigDecimal costPrice = BigDecimal.ZERO;
    public BigDecimal salePrice = BigDecimal.ZERO;
    public int stock;
    public int minStock;
    public boolean active = true;
}
