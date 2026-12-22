package com.hospital.controller;

import com.hospital.entity.Medicine;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.MedicineService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 药品与库存管理。
 */
@WebServlet(name = "medicineServlet", urlPatterns = {"/medicines", "/medicines/form",
        "/medicines/save", "/medicines/stock", "/medicines/delete", "/medicines/toggle"})
public class MedicineServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final MedicineService medicineService = new MedicineService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE);
        String path = servletPath(req);
        if ("/medicines/form".equals(path)) {
            showForm(req, resp);
        } else if ("/medicines/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/medicines/stock".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            medicineService.updateStock(WebUtil.integerParam(req, "id"),
                    WebUtil.intParam(req, "stock", 0), operator);
            redirectWithSuccess(req, resp, "/medicines", "库存已更新");
        } else if ("/medicines/delete".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            medicineService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/medicines", "药品已删除");
        } else if ("/medicines/toggle".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            medicineService.toggleStatus(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/medicines", "药品状态已切换");
        } else {
            list(req, resp);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) {
        String lowStock = WebUtil.param(req, "lowStock");
        req.setAttribute("page", medicineService.page(WebUtil.param(req, "keyword"),
                WebUtil.param(req, "category"), "1".equals(lowStock), pageNo(req), pageSize(req)));
        req.setAttribute("categories", medicineService.listCategories());
        forward(req, resp, "medicine/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp) {
        SecurityUtil.requireRole(currentUser(req), Roles.ADMIN);
        Integer id = WebUtil.integerParam(req, "id");
        Medicine medicine = id == null ? new Medicine() : medicineService.get(id);
        if (id == null) {
            medicine.setStatus(1);
            medicine.setStock(0);
            medicine.setWarnStock(10);
        }
        req.setAttribute("formMedicine", medicine);
        req.setAttribute("categories", medicineService.listCategories());
        forward(req, resp, "medicine/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        SecurityUtil.requireRole(operator, Roles.ADMIN);
        Medicine form = new Medicine();
        form.setId(WebUtil.integerParam(req, "id"));
        form.setCode(WebUtil.param(req, "code"));
        form.setName(WebUtil.param(req, "name"));
        form.setSpec(WebUtil.param(req, "spec"));
        form.setUnit(WebUtil.param(req, "unit"));
        form.setPrice(WebUtil.decimalParam(req, "price"));
        form.setStock(WebUtil.intParam(req, "stock", 0));
        form.setWarnStock(WebUtil.intParam(req, "warnStock", 10));
        form.setCategory(WebUtil.param(req, "category"));
        form.setStatus(WebUtil.intParam(req, "status", 1));
        try {
            medicineService.save(form, operator);
            redirectWithSuccess(req, resp, "/medicines", "药品保存成功");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("formMedicine", form);
            req.setAttribute("categories", medicineService.listCategories());
            forward(req, resp, "medicine/form");
        }
    }
}
