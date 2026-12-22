package com.hospital.controller;

import com.hospital.entity.Bill;
import com.hospital.entity.User;
import com.hospital.service.BillService;
import com.hospital.util.Constants;
import com.hospital.util.DateUtil;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 收费管理：查询、缴费、退费。
 */
@WebServlet(name = "billServlet", urlPatterns = {"/bills", "/bills/pay", "/bills/refund"})
public class BillServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final BillService billService = new BillService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        String path = servletPath(req);
        if ("/bills/pay".equals(path)) {
            billService.pay(WebUtil.integerParam(req, "id"), WebUtil.param(req, "payMethod"), operator);
            redirectWithSuccess(req, resp, "/bills", "缴费成功，收据已生成");
        } else if ("/bills/refund".equals(path)) {
            billService.refund(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/bills", "退费完成");
        } else {
            SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE, Roles.PATIENT);
            req.setAttribute("page", billService.page(WebUtil.param(req, "keyword"),
                    WebUtil.param(req, "status"), WebUtil.param(req, "bizType"),
                    DateUtil.parseDate(WebUtil.param(req, "payDate")), operator,
                    pageNo(req), pageSize(req)));
            req.setAttribute("unpaidAmount", billService.sumByStatus(Constants.BILL_UNPAID));
            req.setAttribute("paidAmount", billService.sumByStatus(Constants.BILL_PAID));
            forward(req, resp, "bill/list");
        }
    }
}
