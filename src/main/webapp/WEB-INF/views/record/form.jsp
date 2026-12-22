<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="书写病历"/>
<c:set var="pageHeading" value="${empty formRecord.id ? '接诊 · 书写病历' : '编辑病历'}"/>
<c:set var="activeMenu" value="records"/>
<%@ include file="../common/header.jspf" %>

<div class="card" style="max-width:900px;">
    <div class="card-head">
        <h3>患者信息</h3>
        <a class="btn btn-sm" href="${ctx}/appointments">返回挂号列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty appointment}">
            <div class="detail-grid">
                <div class="detail-item"><div class="k">患者</div>
                    <div class="v">${fn:escapeXml(appointment.patientName)}（${appointment.patientGender}）</div></div>
                <div class="detail-item"><div class="k">科室</div>
                    <div class="v">${fn:escapeXml(appointment.deptName)}</div></div>
                <div class="detail-item"><div class="k">就诊日期 / 时段</div>
                    <div class="v"><fmt:formatDate value="${appointment.appointDate}" pattern="yyyy-MM-dd"/> ${appointment.timeSlot}</div></div>
                <div class="detail-item"><div class="k">挂号状态</div>
                    <div class="v"><span class="tag">${appointment.statusText}</span></div></div>
                <div class="detail-item" style="grid-column:1/-1;"><div class="k">挂号主诉</div>
                    <div class="v">${empty appointment.symptom ? '-' : fn:escapeXml(appointment.symptom)}</div></div>
            </div>
        </c:if>
    </div>
</div>

<div class="card" style="max-width:900px;">
    <div class="card-head"><h3>病历内容</h3></div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/records/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="id" value="${formRecord.id}">
            <input type="hidden" name="appointmentId" value="${formRecord.appointmentId}">
            <div class="field" style="margin-bottom:14px;">
                <label>主诉</label>
                <textarea name="chiefComplaint" maxlength="500">${fn:escapeXml(formRecord.chiefComplaint)}</textarea>
            </div>
            <div class="field" style="margin-bottom:14px;">
                <label>诊断结论 <span class="req">*</span></label>
                <textarea name="diagnosis" required maxlength="500"
                          placeholder="填写明确诊断，如：急性上呼吸道感染">${fn:escapeXml(formRecord.diagnosis)}</textarea>
            </div>
            <div class="field">
                <label>医嘱</label>
                <textarea name="advice" maxlength="500"
                          placeholder="用药、复查与生活注意事项">${fn:escapeXml(formRecord.advice)}</textarea>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存病历</button>
                <a class="btn" href="${ctx}/records">取消</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
