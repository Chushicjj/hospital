package com.hospital.service;

import com.hospital.dao.MedicineDao;
import com.hospital.entity.Medicine;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.util.AppLog;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.math.BigDecimal;
import java.util.List;

/**
 * 药品与库存业务。
 *
 * <p>药品被处方引用后不允许删除，只能停用，保证历史处方仍能显示药品名称。
 */
public class MedicineService {

    private final MedicineDao medicineDao = new MedicineDao();

    public PageResult<Medicine> page(String keyword, String category, Boolean lowStockOnly,
                                     int pageNo, int pageSize) {
        return medicineDao.page(keyword, category, lowStockOnly, pageNo, pageSize);
    }

    public List<Medicine> listEnabled() {
        return medicineDao.findEnabled();
    }

    public List<String> listCategories() {
        return medicineDao.listCategories();
    }

    public Medicine get(Integer id) {
        ValidationUtil.requireId(id, "药品");
        Medicine medicine = medicineDao.findById(id);
        if (medicine == null) {
            throw new BusinessException("药品不存在或已删除");
        }
        return medicine;
    }

    public void save(Medicine form, User operator) {
        String code = ValidationUtil.notBlank(form.getCode(), "药品编码").toUpperCase();
        if (!code.matches("^[A-Z0-9]{3,30}$")) {
            throw new BusinessException("药品编码只允许 3~30 位字母或数字");
        }
        String name = ValidationUtil.length(form.getName(), "药品名称", 1, 80);
        String spec = ValidationUtil.length(form.getSpec(), "规格", 1, 50);
        String unit = ValidationUtil.length(form.getUnit(), "单位", 1, 10);
        BigDecimal price = form.getPrice();
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("零售单价必须大于 0");
        }
        if (medicineDao.existsCode(code, form.getId())) {
            throw new BusinessException("药品编码「" + code + "」已存在");
        }
        form.setCode(code);
        form.setName(name);
        form.setSpec(spec);
        form.setUnit(unit);
        form.setPrice(price.setScale(2, BigDecimal.ROUND_HALF_UP));
        form.setWarnStock(form.getWarnStock() == null ? 10 : Math.max(form.getWarnStock(), 0));
        form.setCategory(ValidationUtil.optionalLength(form.getCategory(), "药品分类", 30));
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (form.getId() == null) {
            form.setStock(form.getStock() == null ? 0 : Math.max(form.getStock(), 0));
            medicineDao.insert(form);
            AppLog.audit("MEDICINE", operator.getUsername(), "create", code + "/" + name);
        } else {
            get(form.getId());
            medicineDao.update(form);
            AppLog.audit("MEDICINE", operator.getUsername(), "update", code + "/" + name);
        }
    }

    /** 入库/盘点：直接把库存改为指定值。 */
    public void updateStock(Integer id, int stock, User operator) {
        Medicine medicine = get(id);
        if (stock < 0) {
            throw new BusinessException("库存不能为负数");
        }
        medicineDao.updateStock(id, stock);
        AppLog.audit("MEDICINE", operator.getUsername(), "stock",
                medicine.getName() + " " + medicine.getStock() + " -> " + stock);
    }

    public void delete(Integer id, User operator) {
        Medicine medicine = get(id);
        if (medicineDao.countPrescriptionRefs(id) > 0) {
            throw new BusinessException("该药品已被处方引用，无法删除，请改为「停用」");
        }
        medicineDao.delete(id);
        AppLog.audit("MEDICINE", operator.getUsername(), "delete", medicine.getName());
    }

    public void toggleStatus(Integer id, User operator) {
        Medicine medicine = get(id);
        int newStatus = (medicine.getStatus() != null && medicine.getStatus() == 1) ? 0 : 1;
        Medicine update = new Medicine();
        update.setId(medicine.getId());
        update.setCode(medicine.getCode());
        update.setName(medicine.getName());
        update.setSpec(medicine.getSpec());
        update.setUnit(medicine.getUnit());
        update.setPrice(medicine.getPrice());
        update.setWarnStock(medicine.getWarnStock());
        update.setCategory(medicine.getCategory());
        update.setStatus(newStatus);
        medicineDao.update(update);
        AppLog.audit("MEDICINE", operator.getUsername(), "toggle",
                medicine.getName() + " -> " + (newStatus == 1 ? "在售" : "停用"));
    }
}
