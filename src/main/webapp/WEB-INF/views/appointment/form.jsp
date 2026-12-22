<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="新增挂号"/>
<c:set var="pageHeading" value="新增挂号"/>
<c:set var="activeMenu" value="appointments"/>
<%@ include file="../common/header.jspf" %>

<div class="card" style="max-width:860px;">
    <div class="card-head">
        <h3>挂号信息</h3>
        <a class="btn btn-sm" href="${ctx}/appointments">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/appointments/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <div class="form-grid">
                <c:choose>
                    <c:when test="${not empty selfPatient}">
                        <div class="field full">
                            <label>就诊患者</label>
                            <input type="text" value="${fn:escapeXml(selfPatient.name)}（本人）" readonly>
                            <input type="hidden" name="patientId" value="${selfPatient.id}">
                            <span class="help">患者账号只能为本人挂号</span>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="field full">
                            <label>就诊患者 <span class="req">*</span></label>
                            <input type="text" id="patientKeyword" autocomplete="off"
                                   placeholder="输入姓名 / 手机号 / 身份证号搜索患者">
                            <input type="hidden" name="patientId" id="patientId" required>
                            <div id="patientResult" class="hint" data-empty="没有匹配的患者，请先建档"
                                 data-error="搜索失败，请稍后重试" data-selected="已选择：">输入姓名或手机号可搜索患者</div>
                            <span class="help">找不到患者？请先到「患者档案」建档</span>
                        </div>
                    </c:otherwise>
                </c:choose>

                <div class="field">
                    <label>就诊医生 <span class="req">*</span></label>
                    <select name="doctorId" required>
                        <option value="">请选择医生</option>
                        <c:forEach var="doc" items="${doctors}">
                            <option value="${doc.id}" ${param.doctorId eq doc.id ? 'selected' : ''}>
                                ${fn:escapeXml(doc.realName)} · ${fn:escapeXml(doc.deptName)} · ${doc.title}
                                （￥<fmt:formatNumber value="${doc.regFee}" pattern="#,##0.00"/>）
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>就诊日期 <span class="req">*</span></label>
                    <input type="date" name="appointDate" required min="${today}" value="${empty today ? '' : today}">
                    <span class="help">不能早于今天</span>
                </div>
                <div class="field">
                    <label>就诊时段 <span class="req">*</span></label>
                    <select name="timeSlot" required>
                        <c:forEach var="slot" items="${timeSlots}">
                            <option value="${slot}">${slot}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field full">
                    <label>主诉症状</label>
                    <textarea name="symptom" maxlength="255" placeholder="简单描述本次就诊原因"></textarea>
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">提交挂号</button>
                <a class="btn" href="${ctx}/appointments">取消</a>
            </div>
        </form>
    </div>
</div>

<script>
    window.addEventListener('DOMContentLoaded', function () {
        if (window.initPatientPicker) {
            window.initPatientPicker('patientKeyword', 'patientId', 'patientResult');
        }
    });
</script>
<%@ include file="../common/footer.jspf" %>
