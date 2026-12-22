package com.hospital;

import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.UserDao;
import com.hospital.entity.Appointment;
import com.hospital.entity.Bill;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AppointmentService;
import com.hospital.service.BillService;
import com.hospital.util.Constants;
import com.hospital.util.DateUtil;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 挂号与挂号收费集成测试：挂号+收费单事务、取消、缴费与退费联动。
 */
public class AppointmentServiceIntegrationTest extends IntegrationTestBase {

    private final AppointmentService appointmentService = new AppointmentService();
    private final BillService billService = new BillService();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final BillDao billDao = new BillDao();
    private final UserDao userDao = new UserDao();

    private Date tomorrow() {
        return DateUtil.plusDays(DateUtil.today(), 1);
    }

    private long billIdOf(int appointmentId) {
        return TestDatabase.queryLong(
                "SELECT id FROM bill WHERE biz_type = 'REG' AND biz_id = ? ORDER BY id DESC LIMIT 1",
                appointmentId);
    }

    @Test
    public void 挂号应同时生成待缴费收费单且重复挂号被拦截() {
        User nurse = userDao.findByUsername("wangfang");
        int appointmentId = appointmentService.create(3, 1, tomorrow(), "上午", "集成测试挂号", nurse);

        Appointment appointment = appointmentService.get(appointmentId);
        assertEquals(Constants.APPT_BOOKED, appointment.getStatus());
        assertEquals(30.00, appointment.getFee().doubleValue(), 0.001);

        long billId = billIdOf(appointmentId);
        Bill bill = billDao.findById((int) billId);
        assertNotNull(bill);
        assertEquals(Constants.BILL_UNPAID, bill.getStatus());
        assertEquals(Constants.BIZ_REG, bill.getBizType());
        assertEquals(30.00, bill.getAmount().doubleValue(), 0.001);

        try {
            appointmentService.create(3, 1, tomorrow(), "上午", "重复挂号", nurse);
            fail("同患者同医生同日同时段应禁止重复挂号");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("已挂过"));
        }
        assertEquals(1L, TestDatabase.queryLong(
                "SELECT COUNT(*) FROM appointment WHERE patient_id = 3 AND doctor_id = 1 "
                        + "AND status = 'BOOKED' AND appoint_date = ?",
                new java.sql.Date(tomorrow().getTime())));
    }

    @Test
    public void 取消待就诊挂号应同步作废未缴费单() {
        User nurse = userDao.findByUsername("wangfang");
        int appointmentId = appointmentService.create(3, 1, tomorrow(), "下午", "取消测试", nurse);
        long billId = billIdOf(appointmentId);

        appointmentService.cancel(appointmentId, nurse);

        assertEquals(Constants.APPT_CANCELLED, appointmentDao.findById(appointmentId).getStatus());
        assertEquals(Constants.BILL_CANCELLED, billDao.findById((int) billId).getStatus());
    }

    @Test
    public void 已缴费挂号管理员退费应联动取消挂号() {
        User nurse = userDao.findByUsername("wangfang");
        User admin = userDao.findByUsername("admin");
        int appointmentId = appointmentService.create(3, 1, tomorrow(), "下午", "退费测试", nurse);
        long billId = billIdOf(appointmentId);

        billService.pay((int) billId, "CASH", nurse);
        assertEquals(Constants.BILL_PAID, billDao.findById((int) billId).getStatus());

        billService.refund((int) billId, admin);

        assertEquals(Constants.BILL_REFUNDED, billDao.findById((int) billId).getStatus());
        assertEquals(Constants.APPT_CANCELLED, appointmentDao.findById(appointmentId).getStatus());
        // 重复退费必须被拒绝
        try {
            billService.refund((int) billId, admin);
            fail("重复退费应被拒绝");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("只有已缴费"));
        }
    }

    @Test
    public void 已就诊挂号不允许退费() {
        User admin = userDao.findByUsername("admin");
        // 演示数据：挂号 1 状态 VISITED，收费单 1 已缴费
        try {
            billService.refund(1, admin);
            fail("已就诊挂号收费不应允许退费");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("只有待就诊"));
        }
        assertEquals(Constants.BILL_PAID, billDao.findById(1).getStatus());
    }

    @Test
    public void 重复缴费应被拒绝() {
        User nurse = userDao.findByUsername("wangfang");
        User admin = userDao.findByUsername("admin");
        int appointmentId = appointmentService.create(3, 2, tomorrow(), "上午", "重复缴费", nurse);
        long billId = billIdOf(appointmentId);
        billService.pay((int) billId, "WECHAT", nurse);
        try {
            billService.pay((int) billId, "CASH", nurse);
            fail("重复缴费应被拒绝");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("不能重复缴费"));
        }
        // 管理员退费类角色校验：护士不能退费
        try {
            billService.refund((int) billId, nurse);
            fail("护士不能办理退费");
        } catch (com.hospital.exception.ForbiddenException e) {
            assertTrue(e.getMessage().contains("只有管理员"));
        }
        // 防止未使用告警
        assertNotNull(admin);
    }
}
