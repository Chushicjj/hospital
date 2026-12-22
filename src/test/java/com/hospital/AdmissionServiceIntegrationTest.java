package com.hospital;

import com.hospital.dao.UserDao;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AdmissionService;
import com.hospital.service.BillService;
import com.hospital.util.Constants;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 住院业务集成测试：押金收费单、重复入院/床位约束、出院释放与在院退费限制。
 */
public class AdmissionServiceIntegrationTest extends IntegrationTestBase {

    private final AdmissionService admissionService = new AdmissionService();
    private final BillService billService = new BillService();
    private final UserDao userDao = new UserDao();

    @Test
    public void 入院登记应生成押金收费单且重复患者和床位被拦截() {
        User nurse = userDao.findByUsername("wangfang");
        int admissionId = admissionService.admit(3, 1, 1, "T-301", "测试诊断",
                new BigDecimal("500.00"), nurse);

        assertEquals(Constants.ADM_IN_HOSPITAL, TestDatabase.queryString(
                "SELECT status FROM admission WHERE id = ?", admissionId));
        long billId = TestDatabase.queryLong(
                "SELECT id FROM bill WHERE biz_type = 'ADMISSION' AND biz_id = ? ORDER BY id DESC LIMIT 1",
                admissionId);
        assertEquals(Constants.BILL_UNPAID, TestDatabase.queryString(
                "SELECT status FROM bill WHERE id = ?", billId));
        assertEquals(0, BigDecimal.valueOf(500.00).compareTo(BigDecimal.valueOf(
                TestDatabase.queryLong("SELECT ROUND(amount) FROM bill WHERE id = ?", billId))));

        try {
            // 同一患者换床位重复入院
            admissionService.admit(3, 1, 1, "T-302", "重复入院", new BigDecimal("100.00"), nurse);
            fail("在院患者不能重复入院");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("已在院"));
        }

        try {
            // 另一患者占用同一床位
            admissionService.admit(1, 1, 1, "T-301", "重复床位", new BigDecimal("100.00"), nurse);
            fail("已占用床位不能再次安排患者");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("已被占用"));
        }
    }

    @Test
    public void 出院后应释放患者与床位并可再次入院() {
        User nurse = userDao.findByUsername("wangfang");
        int firstId = admissionService.admit(3, 1, 1, "T-401", "首次住院",
                BigDecimal.ZERO, nurse);
        admissionService.discharge(firstId, nurse);
        assertEquals(Constants.ADM_DISCHARGED, TestDatabase.queryString(
                "SELECT status FROM admission WHERE id = ?", firstId));

        // 原患者与原床位均可再次使用
        int secondId = admissionService.admit(3, 1, 1, "T-401", "再次住院",
                new BigDecimal("200.00"), nurse);
        assertEquals(Constants.ADM_IN_HOSPITAL, TestDatabase.queryString(
                "SELECT status FROM admission WHERE id = ?", secondId));
    }

    @Test
    public void 数据库唯一约束应存在且并发送同一床位只成功一例() throws Exception {
        assertEquals(2L, TestDatabase.queryLong(
                "SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name = 'admission' "
                        + "AND index_name IN ('uk_adm_active_patient', 'uk_adm_active_bed') "
                        + "AND non_unique = 0"));

        final User nurse = userDao.findByUsername("wangfang");
        final CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = pool.submit(() -> admitConcurrently(nurse, 3, "T-501", start));
            Future<String> second = pool.submit(() -> admitConcurrently(nurse, 1, "T-501", start));
            start.countDown();
            String result1 = first.get(15, TimeUnit.SECONDS);
            String result2 = second.get(15, TimeUnit.SECONDS);

            assertTrue("结果应为 ok/biz 各一个，实际：" + result1 + "/" + result2,
                    ("ok".equals(result1) && "biz".equals(result2))
                            || ("ok".equals(result2) && "biz".equals(result1)));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1L, TestDatabase.queryLong(
                "SELECT COUNT(*) FROM admission WHERE bed_no = 'T-501' AND status = 'IN_HOSPITAL'"));
    }

    private String admitConcurrently(User nurse, int patientId, String bed, CountDownLatch start)
            throws InterruptedException {
        start.await();
        try {
            admissionService.admit(patientId, 1, 1, bed, "并发测试", BigDecimal.ZERO, nurse);
            return "ok";
        } catch (BusinessException e) {
            return "biz";
        } catch (RuntimeException e) {
            return "unexpected:" + e.getClass().getSimpleName();
        }
    }

    @Test
    public void 在院患者押金不允许退费而已出院患者退费需校验状态联动() {
        User admin = userDao.findByUsername("admin");
        // 演示数据：住院 1 在院，收费单 3 已缴押金
        try {
            billService.refund(3, admin);
            fail("在院患者押金不能退");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("仍在院"));
        }
        assertEquals(Constants.BILL_PAID, TestDatabase.queryString(
                "SELECT status FROM bill WHERE id = 3"));

        // 已出院患者（住院 2，收费单 2 已缴）押金允许退费
        billService.refund(2, admin);
        assertEquals(Constants.BILL_REFUNDED, TestDatabase.queryString(
                "SELECT status FROM bill WHERE id = 2"));
    }
}
