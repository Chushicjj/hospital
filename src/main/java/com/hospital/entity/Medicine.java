package com.hospital.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/** 药品与库存。 */
public class Medicine implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private String code;
    private String name;
    private String spec;
    private String unit;
    private BigDecimal price;
    private Integer stock;
    private Integer warnStock;
    private String category;
    private Integer status;
    private Date createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getWarnStock() {
        return warnStock;
    }

    public void setWarnStock(Integer warnStock) {
        this.warnStock = warnStock;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    /** 库存低于预警线，列表标红并提示补货。 */
    public boolean isLowStock() {
        return stock != null && warnStock != null && stock <= warnStock;
    }

    public boolean isOutOfStock() {
        return stock == null || stock <= 0;
    }

    public String getStockText() {
        if (isOutOfStock()) {
            return "缺货";
        }
        return isLowStock() ? "库存偏低" : "充足";
    }

    public String getDisplayName() {
        return name + " " + spec;
    }
}
