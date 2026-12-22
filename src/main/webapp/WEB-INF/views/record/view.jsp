<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="病历详情"/>
<c:set var="pageHeading" value="病历详情"/>
<c:set var="activeMenu" value="records"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>${fn:escapeXml(record.patientName)} 的病历</h3>
        <div style="display:flex;gap:8px;">
            <c:if test="${loginUser.doctor and empty prescriptions}">
                <a class="btn btn-primary btn-sm" href="${ctx}/prescriptions/form?recordId=${record.id}">开立处方</a>
            </c:if>
            <a class="btn btn-sm" href="${ctx}/records">返回列表</a>
        </div>
    </div>
    <div class="card-body">
        <div class="detail-grid">
            <div class="detail-item"><div class="k">患者</div>
                <div class="v">${fn:escapeXml(record.patientName)}（${record.patientGender} · ${record.patientAge} 岁）</div></div>
            <div class="detail-item"><div class="k">过敏史</div>
                <div class="v">${empty record.allergy ? '无' : fn:escapeXml(record.allergy)}</div></div>
            <div class="detail-item"><div class="k">接诊医生</div>
                <div class="v">${fn:escapeXml(record.doctorName)}（${fn:escapeXml(record.deptName)}）</div></div>
            <div class="detail-item"><div class="k">就诊时间</div>
                <div class="v"><fmt:formatDate value="${record.createTime}" pattern="yyyy-MM-dd HH:mm"/></div></div>
            <div class="detail-item" style="grid-column:1/-1;"><div class="k">主诉</div>
                <div class="v">${empty record.chiefComplaint ? '-' : fn:escapeXml(record.chiefComplaint)}</div></div>
            <div class="detail-item" style="grid-column:1/-1;"><div class="k">诊断结论</div>
                <div class="v" style="font-size:15px;">${fn:escapeXml(record.diagnosis)}</div></div>
            <div class="detail-item" style="grid-column:1/-1;"><div class="k">医嘱</div>
                <div class="v">${empty record.advice ? '-' : fn:escapeXml(record.advice)}</div></div>
        </div>
    </div>
</div>

<div class="form-grid" style="grid-template-columns:1.3fr 1fr;align-items:start;">
    <div class="card">
        <div class="card-head">
            <h3>处方</h3>
            <c:if test="${loginUser.doctor and empty prescriptions}">
                <a class="btn btn-sm btn-primary" href="${ctx}/prescriptions/form?recordId=${record.id}">开立处方</a>
            </c:if>
        </div>
        <div class="card-body">
            <c:choose>
                <c:when test="${empty prescriptions}">
                    <div class="empty"><div class="big">○</div>尚未开立处方</div>
                </c:when>
                <c:otherwise>
                    <c:forEach var="pres" items="${prescriptions}">
                        <div style="border:1px solid var(--line);border-radius:8px;padding:12px;margin-bottom:12px;">
                            <div style="display:flex;justify-content:space-between;gap:10px;flex-wrap:wrap;">
                                <div>
                                    <strong>处方 #${pres.id}</strong>
                                    <span class="tag ${pres.dispensed ? 'tag-ok' : (pres.refunded ? '' : 'tag-warn')}">${pres.statusText}</span>
                                </div>
                                <div>￥<fmt:formatNumber value="${pres.totalAmount}" pattern="#,##0.00"/> ·
                                    <a href="${ctx}/prescriptions/view?id=${pres.id}">查看明细</a>
                                </div>
                            </div>
                            <table class="data" style="min-width:0;margin-top:8px;">
                                <thead><tr><th>药品</th><th>数量</th><th>用法用量</th><th>金额</th></tr></thead>
                                <tbody>
                                <c:forEach var="item" items="${pres.items}">
                                    <tr>
                                        <td>${fn:escapeXml(item.medicineName)} <span class="hint">${fn:escapeXml(item.spec)}</span></td>
                                        <td>${item.quantity} ${fn:escapeXml(item.unit)}</td>
                                        <td class="hint">${empty item.dosage ? '-' : fn:escapeXml(item.dosage)}</td>
                                        <td class="num">￥<fmt:formatNumber value="${item.amount}" pattern="#,##0.00"/></td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h3>检查报告 / 附件</h3></div>
        <div class="card-body">
            <c:forEach var="file" items="${attachments}">
                <div style="display:flex;justify-content:space-between;gap:10px;padding:8px 0;border-bottom:1px dashed var(--line);">
                    <div>
                        <a href="${ctx}/files/download?id=${file.id}">${fn:escapeXml(file.originalName)}</a>
                        <div class="hint">${file.sizeText} · ${fn:escapeXml(file.uploaderName)}</div>
                    </div>
                    <div class="hint"><fmt:formatDate value="${file.createTime}" pattern="MM-dd HH:mm"/></div>
                </div>
            </c:forEach>
            <c:if test="${empty attachments}">
                <div class="hint" style="padding:8px 0;">暂无附件</div>
            </c:if>
            <c:if test="${not loginUser.patient}">
                <form method="post" action="${ctx}/records/upload?id=${record.id}"
                      enctype="multipart/form-data" style="margin-top:12px;">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="file" name="file" required>
                    <div class="hint">支持 jpg / png / pdf / doc，≤ 5MB；文件名会自动重命名</div>
                    <button type="submit" class="btn btn-sm" style="margin-top:8px;">上传附件</button>
                </form>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
