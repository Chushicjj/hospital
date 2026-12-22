<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="开立处方"/>
<c:set var="pageHeading" value="开立处方"/>
<c:set var="activeMenu" value="prescriptions"/>
<%@ include file="../common/header.jspf" %>

<div class="card" style="max-width:980px;">
    <div class="card-head">
        <h3>患者与诊断</h3>
        <a class="btn btn-sm" href="${ctx}/records/view?id=${record.id}">返回病历</a>
    </div>
    <div class="card-body">
        <div class="detail-grid">
            <div class="detail-item"><div class="k">患者</div>
                <div class="v">${fn:escapeXml(record.patientName)}（${record.patientGender} · ${record.patientAge} 岁）</div></div>
            <div class="detail-item"><div class="k">过敏史</div>
                <div class="v">${empty record.allergy ? '无' : fn:escapeXml(record.allergy)}</div></div>
            <div class="detail-item"><div class="k">科室</div>
                <div class="v">${fn:escapeXml(record.deptName)}</div></div>
            <div class="detail-item" style="grid-column:1/-1;"><div class="k">诊断结论</div>
                <div class="v">${fn:escapeXml(record.diagnosis)}</div></div>
        </div>
    </div>
</div>

<div class="card" style="max-width:980px;">
    <div class="card-head">
        <h3>处方明细</h3>
        <span class="hint">金额按数据库单价自动计算，库存不足会在提交时回滚并提示</span>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <form method="post" action="${ctx}/prescriptions/save" id="prescriptionForm">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="recordId" value="${record.id}">
            <select id="medicineTemplate" style="display:none">
                <option value="">请选择药品</option>
                <c:forEach var="med" items="${medicines}">
                    <option value="${med.id}" data-price="${med.price}" data-stock="${med.stock}">
                        ${fn:escapeXml(med.name)} ${fn:escapeXml(med.spec)} · ￥${med.price} · 库存 ${med.stock}
                    </option>
                </c:forEach>
            </select>

            <div class="med-rows" id="medRows" data-qty-title="数量"
                 data-dosage-placeholder="用法用量，如：每日三次，每次一片"
                 data-remove-text="移除"></div>
            <div style="margin-top:12px;display:flex;gap:10px;align-items:center;flex-wrap:wrap;">
                <button type="button" class="btn" onclick="addMedRow()">＋ 添加药品</button>
                <span class="hint">合计：￥<strong id="medTotal">0.00</strong></span>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存处方并生成收费单</button>
                <a class="btn" href="${ctx}/records/view?id=${record.id}">取消</a>
            </div>
        </form>
    </div>
</div>

<script>
    window.addEventListener('DOMContentLoaded', function () {
        addMedRow();
    });
</script>
<%@ include file="../common/footer.jspf" %>
