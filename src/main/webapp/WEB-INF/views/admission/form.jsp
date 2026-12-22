<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="入院登记"/>
<c:set var="pageHeading" value="入院登记"/>
<c:set var="activeMenu" value="admissions"/>
<%@ include file="../common/header.jspf" %>

<div class="card" style="max-width:860px;">
    <div class="card-head">
        <h3>住院信息</h3>
        <a class="btn btn-sm" href="${ctx}/admissions">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/admissions/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <div class="form-grid">
                <div class="field full">
                    <label>患者 <span class="req">*</span></label>
                    <input type="text" id="patientKeyword" autocomplete="off"
                           placeholder="输入姓名 / 手机号 / 身份证号搜索患者">
                    <input type="hidden" name="patientId" id="patientId" required>
                    <div id="patientResult" class="hint" data-empty="没有匹配的患者，请先建档"
                                 data-error="搜索失败，请稍后重试" data-selected="已选择：">输入姓名或手机号可搜索患者</div>
                </div>
                <div class="field">
                    <label>住院科室 <span class="req">*</span></label>
                    <select name="deptId" id="deptSelect" required>
                        <option value="">请选择科室</option>
                        <c:forEach var="dept" items="${departments}">
                            <option value="${dept.id}">${fn:escapeXml(dept.name)}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>主管医生 <span class="req">*</span></label>
                    <select name="doctorId" id="doctorSelect" required
                            data-placeholder-choose="请选择医生" data-placeholder-dept="请先选择科室">
                        <option value="">请先选择科室</option>
                        <c:forEach var="doc" items="${doctors}">
                            <option value="${doc.id}" data-dept="${doc.deptId}">
                                ${fn:escapeXml(doc.realName)} · ${fn:escapeXml(doc.deptName)} · ${doc.title}
                            </option>
                        </c:forEach>
                    </select>
                    <span class="help">只能选择本科室医生</span>
                </div>
                <div class="field">
                    <label>床位号 <span class="req">*</span></label>
                    <input type="text" name="bedNo" required maxlength="20" placeholder="如 A-302-1">
                </div>
                <div class="field">
                    <label>预交押金（元）</label>
                    <input type="number" name="deposit" step="0.01" min="0" value="0.00">
                    <span class="help">大于 0 时自动生成住院押金收费单</span>
                </div>
                <div class="field full">
                    <label>入院诊断</label>
                    <textarea name="diagnosis" maxlength="200"></textarea>
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">提交入院登记</button>
                <a class="btn" href="${ctx}/admissions">取消</a>
            </div>
        </form>
    </div>
</div>

<script>
    window.addEventListener('DOMContentLoaded', function () {
        if (window.initPatientPicker) {
            window.initPatientPicker('patientKeyword', 'patientId', 'patientResult');
        }
        if (window.initDeptDoctorFilter) {
            window.initDeptDoctorFilter('deptSelect', 'doctorSelect');
        }
    });
</script>
<%@ include file="../common/footer.jspf" %>
