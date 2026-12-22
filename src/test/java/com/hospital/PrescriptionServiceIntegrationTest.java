package com.hospital;

import com.hospital.dao.BillDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.dao.UserDao;
import com.hospital.entity.Bill;
import com.hospital.entity.Prescription;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.BillService;
import com.hospital.service.PrescriptionService;
import com.hospital.util.Constants;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 处方与药费集成测试：库存扣减、事务回滚、并发唯一约束、发药与退费联动。
 */
public class PrescriptionServiceIntegrationTest extends IntegrationTestBase {

    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final BillService billService = new BillService();
    private final PrescriptionDao prescriptionDao = new PrescriptionDao();
    private final BillDao billDao = new BillDao();
    private final UserDao userDao = new UserDao();

    private long billIdOf(int prescriptionId) {
        return TestDatabase.queryLong(
                "SELECT id FROM bill WHERE biz_type = 'PRESCRIPTION' AND biz_id = ? ORDER BY id DESC LIMIT 1",
                prescriptionId);
    }

    private long stockOf(int medicineId) {
        return TestDatabase.queryLong("SELECT stock FROM medicine WHERE id = ?", medicineId);
    }

    @Test
    public void 开方应扣库存并生成待缴费药费单() {
        User doctor = userDao.findByUsername("zhangwei");
        int prescriptionId = prescriptionService.create(5,
                new Integer[]{1, 2}, new Integer[]{2, 1},
                new String[]{"每日三次，每次两粒", "疼痛时服用"}, doctor);

        Prescription prescription = prescriptionDao.findById(prescriptionId);
        assertNotNull(prescription);
        assertEquals(Constants.PRES_ISSUED, prescription.getStatus());
        assertEquals(new BigDecimal("59.00"), prescription.getTotalAmount());
        assertEquals(2, prescription.getItems().size());
        assertEquals(318L, stockOf(1));
        assertEquals(179L, stockOf(2));

        Bill bill = billDao.findById((int) billIdOf(prescriptionId));
        assertNotNull(bill);
        assertEquals(Constants.BILL_UNPAID, bill.getStatus());
        assertEquals(Constants.BIZ_PRESCRIPTION, bill.getBizType());
        assertEquals(0, bill.getAmount().compareTo(new BigDecimal("59.00")));

        // 重复开方被业务校验拦截
        try {
            prescriptionService.create(5, new Integer[]{1}, new Integer[]{1}, new String[]{"x"}, doctor);
            fail("同一病历不能重复开方");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("已开过处方"));
        }
        assertEquals(1L, TestDatabase.queryLong(
                "SELECT COUNT(*) FROM prescription WHERE record_id = 5"));
    }

    @Test
    public void 药品库存不足应整体回滚处方明细与收费单() {
        User doctor = userDao.findByUsername("lina");
        long billCountBefore = TestDatabase.queryLong("SELECT COUNT(*) FROM bill WHERE biz_type = 'PRESCRIPTION'");
        try {
            // 病历 6 属于李娜；药品 6 库存仅 8
            prescriptionService.create(6, new Integer[]{6}, new Integer[]{9},
                    new String[]{"每日三次"}, doctor);
            fail("库存不足应抛出 BusinessException");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("库存不足"));
        }
        assertEquals(0L, TestDatabase.queryLong("SELECT COUNT(*) FROM prescription WHERE record_id = 6"));
        assertEquals(0L, TestDatabase.queryLong(
                "SELECT COUNT(*) FROM prescription_item WHERE medicine_id = 6"));
        assertEquals(8L, stockOf(6));
        assertEquals(billCountBefore,
                TestDatabase.queryLong("SELECT COUNT(*) FROM bill WHERE biz_type = 'PRESCRIPTION'"));
    }

    @Test
    public void 数据库唯一索引应兜底且并发开方只成功一张() throws Exception {
        assertEquals(1L, TestDatabase.queryLong(
                "SELECT COUNT(*) FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name = 'prescription' "
                        + "AND index_name = 'uk_pres_record' AND non_unique = 0"));

        final User doctor = userDao.findByUsername("zhangwei");
        final CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = pool.submit(() -> submitPrescription(doctor, start));
            Future<String> second = pool.submit(() -> submitPrescription(doctor, start));
            start.countDown();
            String result1 = first.get(15, TimeUnit.SECONDS);
            String result2 = second.get(15, TimeUnit.SECONDS);

            // 两个线程竞争，顺序不固定：必须恰好一个成功、一个被业务规则拦截
            assertTrue("结果应为 ok/biz 各一个，实际：" + result1 + "/" + result2,
                    ("ok".equals(result1) && "biz".equals(result2))
                            || ("ok".equals(result2) && "biz".equals(result1)));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1L, TestDatabase.queryLong(
                "SELECT COUNT(*) FROM prescription WHERE record_id = 5"));
        assertEquals(319L, stockOf(1));
    }

    private String submitPrescription(User doctor, CountDownLatch start) throws InterruptedException {
        start.await();
        try {
            prescriptionService.create(5, new Integer[]{1}, new Integer[]{1},
                    new String[]{"每日一次"}, doctor);
            return "ok";
        } catch (BusinessException e) {
            return "biz";
        } catch (RuntimeException e) {
            return "unexpected:" + e.getClass().getSimpleName();
        }
    }

    @Test
    public void 未发药处方退费应回退库存并标记处方已退费() {
        User doctor = userDao.findByUsername("zhangwei");
        User nurse = userDao.findByUsername("wangfang");
        User admin = userDao.findByUsername("admin");
        int prescriptionId = prescriptionService.create(5, new Integer[]{1}, new Integer[]{2},
                new String[]{"每日三次"}, doctor);
        assertEquals(318L, stockOf(1));
        long billId = billIdOf(prescriptionId);
        billService.pay((int) billId, "CASH", nurse);

        billService.refund((int) billId, admin);

        assertEquals(320L, stockOf(1));
        Prescription prescription = prescriptionDao.findById(prescriptionId);
        assertEquals(Constants.PRES_REFUNDED, prescription.getStatus());
        assertEquals("已退费", prescription.getStatusText());
        assertEquals(Constants.BILL_REFUNDED, billDao.findById((int) billId).getStatus());

        // 已退费处方不能继续发药
        try {
            prescriptionService.dispense(prescriptionId, nurse);
            fail("已退费处方不能发药");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("已退费"));
        }
    }

    @Test
    public void 已发药处方不允许退费() {
        User doctor = userDao.findByUsername("zhangwei");
        User nurse = userDao.findByUsername("wangfang");
        User admin = userDao.findByUsername("admin");
        int prescriptionId = prescriptionService.create(5, new Integer[]{1}, new Integer[]{1},
                new String[]{"每日一次"}, doctor);
        long billId = billIdOf(prescriptionId);
        billService.pay((int) billId, "WECHAT", nurse);
        prescriptionService.dispense(prescriptionId, nurse);
        assertEquals(Constants.PRES_DISPENSED, prescriptionDao.findById(prescriptionId).getStatus());

        try {
            billService.refund((int) billId, admin);
            fail("已发药处方不能直接退费");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("已发药"));
        }
        assertEquals(Constants.PRES_DISPENSED, prescriptionDao.findById(prescriptionId).getStatus());
        assertEquals(Constants.BILL_PAID, billDao.findById((int) billId).getStatus());
        assertEquals(319L, stockOf(1));
    }
}
