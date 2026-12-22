<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="处方详情"/>
<c:set var="pageHeading" value="处方详情"/>
<c:set var="activeMenu" value="prescriptions"/>
<%@ include file="../common/header.jspf" %>

<div class="card" style="max-width:900px;">
    <div class="card-head">
        <h3>处方 #${prescription.id}</h3>
        <div style="display:flex;gap:8px;">
            <c:if test="${not prescription.dispensed and not loginUser.patient}">
                <form method="post" action="${ctx}/prescriptions/dispense" style="display:inline"
                      onsubmit="return confirm('确认已按处方发药？');">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="id" value="${prescription.id}">
                    <button type="submit" class="btn btn-sm btn-primary">发药</button>
                </form>
            </c:if>
            <a class="btn btn-sm" href="${ctx}/prescriptions">返回列表</a>
        </div>
    </div>
    <div class="card-body">
        <div class="detail-grid">
            <div class="detail-item"><div class="k">患者</div>
                <div class="v">${fn:escapeXml(prescription.patientName)}</div></div>
            <div class="detail-item"><div class="k">开方医生</div>
                <div class="v">${fn:escapeXml(prescription.doctorName)}（${fn:escapeXml(prescription.deptName)}）</div></div>
            <div class="detail-item"><div class="k">开方时间</div>
                <div class="v"><fmt:formatDate value="${prescription.createTime}" pattern="yyyy-MM-dd HH:mm"/></div></div>
            <div class="detail-item"><div class="k">状态</div>
                <div class="v"><span class="tag ${prescription.dispensed ? 'tag-ok' : (prescription.refunded ? '' : 'tag-warn')}">${prescription.statusText}</span></div></div>
            <div class="detail-item" style="grid-column:1/-1;"><div class="k">诊断</div>
                <div class="v">${fn:escapeXml(prescription.diagnosis)}</div></div>
        </div>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>药品</th><th>规格</th><th>数量</th><th>用法用量</th><th>单价</th><th>金额</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${prescription.items}">
                    <tr>
                        <td>${fn:escapeXml(item.medicineName)}</td>
                        <td>${fn:escapeXml(item.spec)}</td>
                        <td>${item.quantity} ${fn:escapeXml(item.unit)}</td>
                        <td class="hint">${empty item.dosage ? '-' : fn:escapeXml(item.dosage)}</td>
                        <td class="num">￥<fmt:formatNumber value="${item.unitPrice}" pattern="#,##0.00"/></td>
                        <td class="num">￥<fmt:formatNumber value="${item.amount}" pattern="#,##0.00"/></td>
                    </tr>
                </c:forEach>
                </tbody>
                <tfoot>
                <tr>
                    <th colspan="5" style="text-align:right;">合计</th>
                    <th class="num">￥<fmt:formatNumber value="${prescription.totalAmount}" pattern="#,##0.00"/></th>
                </tr>
                </tfoot>
            </table>
        </div>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
