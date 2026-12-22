<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="药品管理"/>
<c:set var="pageHeading" value="${empty formMedicine.id ? '新增药品' : '编辑药品'}"/>
<c:set var="activeMenu" value="medicines"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>药品信息</h3>
        <a class="btn btn-sm" href="${ctx}/medicines">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/medicines/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="id" value="${formMedicine.id}">
            <div class="form-grid">
                <div class="field">
                    <label>药品编码 <span class="req">*</span></label>
                    <input type="text" name="code" required maxlength="30"
                           value="${fn:escapeXml(formMedicine.code)}" placeholder="如 M0001">
                </div>
                <div class="field">
                    <label>药品名称 <span class="req">*</span></label>
                    <input type="text" name="name" required maxlength="80"
                           value="${fn:escapeXml(formMedicine.name)}">
                </div>
                <div class="field">
                    <label>规格 <span class="req">*</span></label>
                    <input type="text" name="spec" required maxlength="50"
                           value="${fn:escapeXml(formMedicine.spec)}" placeholder="如 0.25g*24 粒">
                </div>
                <div class="field">
                    <label>单位 <span class="req">*</span></label>
                    <input type="text" name="unit" required maxlength="10"
                           value="${fn:escapeXml(formMedicine.unit)}" placeholder="盒 / 瓶 / 袋">
                </div>
                <div class="field">
                    <label>零售单价（元） <span class="req">*</span></label>
                    <input type="number" name="price" step="0.01" min="0.01" required
                           value="${formMedicine.price}">
                </div>
                <c:choose>
                    <c:when test="${empty formMedicine.id}">
                        <div class="field">
                            <label>初始库存</label>
                            <input type="number" name="stock" min="0" value="${formMedicine.stock}">
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="field">
                            <label>当前库存</label>
                            <input type="text" value="${formMedicine.stock}" readonly>
                            <span class="help">库存请到列表页用「入库」调整，避免覆盖并发扣减</span>
                        </div>
                    </c:otherwise>
                </c:choose>
                <div class="field">
                    <label>库存预警线</label>
                    <input type="number" name="warnStock" min="0" value="${formMedicine.warnStock}">
                </div>
                <div class="field">
                    <label>药品分类</label>
                    <input type="text" name="category" maxlength="30" list="categoryList"
                           value="${fn:escapeXml(formMedicine.category)}">
                    <datalist id="categoryList">
                        <c:forEach var="cat" items="${categories}">
                            <option value="${fn:escapeXml(cat)}"></option>
                        </c:forEach>
                    </datalist>
                </div>
                <div class="field">
                    <label>状态</label>
                    <select name="status">
                        <option value="1" ${formMedicine.status == 1 ? 'selected' : ''}>在售</option>
                        <option value="0" ${formMedicine.status == 0 ? 'selected' : ''}>停用</option>
                    </select>
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存</button>
                <a class="btn" href="${ctx}/medicines">取消</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
