<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="患者档案"/>
<c:set var="pageHeading" value="${empty formPatient.id ? '新建患者档案' : '编辑患者档案'}"/>
<c:set var="activeMenu" value="patients"/>
<%@ include file="../common/header.jspf" %>
<fmt:formatDate value="${formPatient.birthDate}" pattern="yyyy-MM-dd" var="birthValue"/>

<div class="card">
    <div class="card-head">
        <h3>${empty formPatient.id ? '填写患者基本信息' : fn:escapeXml(formPatient.name)}</h3>
        <a class="btn btn-sm" href="${ctx}/patients">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/patients/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="id" value="${formPatient.id}">
            <div class="form-grid">
                <div class="field">
                    <label>姓名 <span class="req">*</span></label>
                    <input type="text" name="name" required maxlength="20"
                           value="${fn:escapeXml(formPatient.name)}">
                </div>
                <div class="field">
                    <label>性别 <span class="req">*</span></label>
                    <select name="gender">
                        <option value="男" ${formPatient.gender eq '女' ? '' : 'selected'}>男</option>
                        <option value="女" ${formPatient.gender eq '女' ? 'selected' : ''}>女</option>
                    </select>
                </div>
                <div class="field">
                    <label>出生日期 <span class="req">*</span></label>
                    <input type="date" name="birthDate" required value="${birthValue}">
                </div>
                <div class="field">
                    <label>身份证号 <span class="req">*</span></label>
                    <input type="text" name="idCard" required maxlength="18"
                           value="${fn:escapeXml(formPatient.idCard)}" placeholder="18 位，系统会校验校验位">
                </div>
                <div class="field">
                    <label>手机号 <span class="req">*</span></label>
                    <input type="tel" name="phone" required maxlength="11" pattern="1[3-9][0-9]{9}"
                           value="${fn:escapeXml(formPatient.phone)}">
                </div>
                <div class="field">
                    <label>血型</label>
                    <select name="bloodType">
                        <c:forTokens var="bt" items="A,B,O,AB,未知" delims=",">
                            <option value="${bt}" ${formPatient.bloodType eq bt ? 'selected' : ''}>${bt}</option>
                        </c:forTokens>
                    </select>
                </div>
                <div class="field full">
                    <label>过敏史</label>
                    <input type="text" name="allergy" maxlength="200"
                           value="${fn:escapeXml(formPatient.allergy)}" placeholder="如：青霉素过敏；无则留空">
                </div>
                <div class="field full">
                    <label>联系地址</label>
                    <input type="text" name="address" maxlength="200"
                           value="${fn:escapeXml(formPatient.address)}">
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存档案</button>
                <a class="btn" href="${ctx}/patients">取消</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
