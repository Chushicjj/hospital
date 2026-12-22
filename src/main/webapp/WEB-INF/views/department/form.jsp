<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="科室管理"/>
<c:set var="pageHeading" value="${empty formDept.id ? '新增科室' : '编辑科室'}"/>
<c:set var="activeMenu" value="departments"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>科室信息</h3>
        <a class="btn btn-sm" href="${ctx}/departments">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/departments/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="id" value="${formDept.id}">
            <div class="form-grid">
                <div class="field">
                    <label>科室编码 <span class="req">*</span></label>
                    <input type="text" name="code" required maxlength="20"
                           value="${fn:escapeXml(formDept.code)}" placeholder="如 NEIKE，2~20 位字母数字">
                </div>
                <div class="field">
                    <label>科室名称 <span class="req">*</span></label>
                    <input type="text" name="name" required maxlength="50"
                           value="${fn:escapeXml(formDept.name)}">
                </div>
                <div class="field">
                    <label>科室位置</label>
                    <input type="text" name="location" maxlength="100"
                           value="${fn:escapeXml(formDept.location)}" placeholder="如 门诊楼 2 层">
                </div>
                <div class="field">
                    <label>联系电话</label>
                    <input type="text" name="phone" maxlength="20"
                           value="${fn:escapeXml(formDept.phone)}">
                </div>
                <div class="field full">
                    <label>科室简介</label>
                    <textarea name="description" maxlength="255">${fn:escapeXml(formDept.description)}</textarea>
                </div>
                <div class="field">
                    <label>状态</label>
                    <select name="status">
                        <option value="1" ${formDept.status == 1 ? 'selected' : ''}>启用</option>
                        <option value="0" ${formDept.status == 0 ? 'selected' : ''}>停用</option>
                    </select>
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存</button>
                <a class="btn" href="${ctx}/departments">取消</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
