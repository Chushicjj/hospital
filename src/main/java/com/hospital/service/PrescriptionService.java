package com.hospital.service;

import com.hospital.dao.BillDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.MedicalRecordDao;
import com.hospital.dao.MedicineDao;
import com.hospital.dao.PatientDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.entity.Bill;
import com.hospital.entity.Doctor;
import com.hospital.entity.MedicalRecord;
import com.hospital.entity.Medicine;
import com.hospital.entity.Patient;
import com.hospital.entity.Prescription;
import com.hospital.entity.PrescriptionItem;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.DataAccessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.BillNoUtil;
import com.hospital.util.Constants;
import com.hospital.util.DBUtil;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 处方业务。
 *
 * <p>开处方是本系统最典型的多表事务：处方主表 + 明细表 + 药品库存 + 收费单，
 * 四步必须同时成功。任一药品库存不足都会回滚，不会出现「明细写了、库存没扣」。
 */
public class PrescriptionService {

    private final PrescriptionDao prescriptionDao = new PrescriptionDao();
    private final MedicineDao medicineDao = new MedicineDao();
    private final MedicalRecordDao recordDao = new MedicalRecordDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final PatientDao patientDao = new PatientDao();
    private final BillDao billDao = new BillDao();

    public PageResult<Prescription> page(String keyword, User user, int pageNo, int pageSize) {
        Integer patientId = null;
        Integer doctorId = null;
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null) {
                return PageResult.empty(pageNo, pageSize);
            }
            patientId = patient.getId();
        } else if (user.isDoctor()) {
            Doctor doctor = doctorDao.findByUserId(user.getId());
            if (doctor == null) {
                return PageResult.empty(pageNo, pageSize);
            }
            doctorId = doctor.getId();
        }
        return prescriptionDao.page(keyword, patientId, doctorId, null, pageNo, pageSize);
    }

    public Prescription get(Integer id) {
        ValidationUtil.requireId(id, "处方");
        Prescription prescription = prescriptionDao.findById(id);
        if (prescription == null) {
            throw new BusinessException("处方不存在");
        }
        return prescription;
    }

    public Prescription getScoped(Integer id, User user) {
        Prescription prescription = get(id);
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null || !patient.getId().equals(prescription.getPatientId())) {
                throw new ForbiddenException("无权查看他人的处方");
            }
        } else if (user.isDoctor()) {
            Doctor doctor = doctorDao.findByUserId(user.getId());
            if (doctor == null || !doctor.getId().equals(prescription.getDoctorId())) {
                throw new ForbiddenException("无权查看其他医生开立的处方");
            }
        }
        return prescription;
    }

    /** 开立处方，返回新处方主键。 */
    public int create(Integer recordId, Integer[] medicineIds, Integer[] quantities, String[] dosages,
                      User operator) {
        if (!operator.isDoctor()) {
            throw new ForbiddenException("只有医生可以开立处方");
        }
        final Doctor doctor = doctorDao.findByUserId(operator.getId());
        if (doctor == null) {
            throw new BusinessException("当前账号未关联医生档案");
        }
        final MedicalRecord record = recordDao.findById(ValidationUtil.requireId(recordId, "病历"));
        if (record == null) {
            throw new BusinessException("病历不存在");
        }
        if (!doctor.getId().equals(record.getDoctorId())) {
            throw new ForbiddenException("只能为自己的接诊记录开方");
        }
        if (prescriptionDao.countByRecord(recordId) > 0) {
            throw new BusinessException("该病历已开过处方，请勿重复开方");
        }

        List<PrescriptionItem> items = buildItems(medicineIds, quantities, dosages);
        BigDecimal total = BigDecimal.ZERO;
        for (PrescriptionItem item : items) {
            total = total.add(item.getAmount());
        }
        final BigDecimal totalAmount = total.setScale(2, BigDecimal.ROUND_HALF_UP);

        final Prescription prescription = new Prescription();
        prescription.setRecordId(record.getId());
        prescription.setPatientId(record.getPatientId());
        prescription.setDoctorId(doctor.getId());
        prescription.setTotalAmount(totalAmount);
        prescription.setStatus(Constants.PRES_ISSUED);

        final Bill bill = new Bill();
        bill.setBillNo(BillNoUtil.next());
        bill.setPatientId(record.getPatientId());
        bill.setBizType(Constants.BIZ_PRESCRIPTION);
        bill.setAmount(totalAmount);
        bill.setStatus(Constants.BILL_UNPAID);

        final List<PrescriptionItem> finalItems = items;
        int prescriptionId;
        try {
            prescriptionId = DBUtil.inTransaction(new DBUtil.TxCallback<Integer>() {
                @Override
                public Integer execute(Connection conn) {
                    int id = prescriptionDao.insert(conn, prescription);
                    for (PrescriptionItem item : finalItems) {
                        item.setPrescriptionId(id);
                    }
                    prescriptionDao.batchInsertItems(conn, finalItems);
                    for (PrescriptionItem item : finalItems) {
                        // 原子扣减：库存不足时返回 0 行，抛异常触发整体回滚
                        if (medicineDao.deductStock(conn, item.getMedicineId(), item.getQuantity()) == 0) {
                            throw new BusinessException("药品库存不足，处方已撤销");
                        }
                    }
                    bill.setBizId(id);
                    billDao.insert(conn, bill);
                    return id;
                }
            });
        } catch (DataAccessException e) {
            // 并发提交时由 uk_pres_record 唯一索引兜底，避免一份病历开出两张处方
            if (DBUtil.isDuplicateKey(e)) {
                throw new BusinessException("该病历已开过处方，请勿重复开方");
            }
            throw e;
        }
        AppLog.audit("PRESCRIPTION", operator.getUsername(), "create",
                "record=" + record.getId() + ", items=" + finalItems.size() + ", amount=" + totalAmount);
        return prescriptionId;
    }

    /**
     * 校验并组装处方明细：合并重复药品、校验数量、按数据库单价计算金额。
     */
    private List<PrescriptionItem> buildItems(Integer[] medicineIds, Integer[] quantities, String[] dosages) {
        if (medicineIds == null || medicineIds.length == 0) {
            throw new BusinessException("请至少选择一种药品");
        }
        Map<Integer, Integer> merged = new LinkedHashMap<Integer, Integer>();
        Map<Integer, String> dosageMap = new LinkedHashMap<Integer, String>();
        for (int i = 0; i < medicineIds.length; i++) {
            Integer medicineId = medicineIds[i];
            if (medicineId == null || medicineId <= 0) {
                continue;
            }
            int quantity = (quantities != null && i < quantities.length && quantities[i] != null)
                    ? quantities[i] : 0;
            if (quantity <= 0) {
                throw new BusinessException("药品数量必须大于 0");
            }
            if (quantity > 999) {
                throw new BusinessException("单种药品数量不能超过 999");
            }
            Integer old = merged.get(medicineId);
            merged.put(medicineId, old == null ? quantity : old + quantity);
            if (dosages != null && i < dosages.length) {
                dosageMap.put(medicineId, ValidationUtil.optionalLength(dosages[i], "用法用量", 100));
            }
        }
        if (merged.isEmpty()) {
            throw new BusinessException("请至少选择一种药品");
        }

        List<PrescriptionItem> items = new ArrayList<PrescriptionItem>();
        for (Map.Entry<Integer, Integer> entry : merged.entrySet()) {
            Medicine medicine = medicineDao.findById(entry.getKey());
            if (medicine == null || medicine.getStatus() == null || medicine.getStatus() != 1) {
                throw new BusinessException("药品不存在或已停用");
            }
            if (medicine.getStock() < entry.getValue()) {
                throw new BusinessException("「" + medicine.getName() + "」库存不足，当前库存 "
                        + medicine.getStock() + " " + medicine.getUnit());
            }
            PrescriptionItem item = new PrescriptionItem();
            item.setMedicineId(medicine.getId());
            item.setQuantity(entry.getValue());
            item.setDosage(dosageMap.get(medicine.getId()));
            // 单价一律以数据库为准，不采信页面提交的价格
            item.setUnitPrice(medicine.getPrice());
            item.setAmount(medicine.getPrice().multiply(BigDecimal.valueOf(entry.getValue()))
                    .setScale(2, BigDecimal.ROUND_HALF_UP));
            items.add(item);
        }
        return items;
    }

    /** 发药：待发药 -> 已发药，护士、管理员或开方医生可操作。 */
    public void dispense(Integer id, User operator) {
        final Prescription prescription = getScoped(id, operator);
        if (prescription.isRefunded()) {
            throw new BusinessException("该处方已退费，不能发药");
        }
        if (prescription.isDispensed()) {
            throw new BusinessException("该处方已发药，无需重复操作");
        }
        if (!operator.isDoctor() && !operator.isAdmin() && !"NURSE".equals(operator.getRole())) {
            throw new ForbiddenException("无权执行发药操作");
        }
        DBUtil.inTransaction(new DBUtil.TxCallback<Void>() {
            @Override
            public Void execute(Connection conn) {
                if (prescriptionDao.updateStatus(conn, prescription.getId(), Constants.PRES_DISPENSED) == 0) {
                    throw new BusinessException("处方状态已变更，请刷新后重试");
                }
                return null;
            }
        });
        AppLog.audit("PRESCRIPTION", operator.getUsername(), "dispense", "id=" + id);
    }
}
