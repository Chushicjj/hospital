<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="挂号详情"/>
<c:set var="pageHeading" value="挂号详情"/>
<c:set var="activeMenu" value="appointments"/>
<%@ include file="../common/header.jspf" %>
<c:url var="billUrl" value="/bills">
    <c:param name="keyword" value="${appointment.patientName}"/>
</c:url>

<div class="card">
    <div class="card-head">
        <div>
            <h3>挂号单 #${appointment.id}</h3>
            <div class="hint">创建于 <fmt:formatDate value="${appointment.createTime}" pattern="yyyy-MM-dd HH:mm"/></div>
        </div>
        <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
            <span class="tag ${appointment.status eq 'BOOKED' ? 'tag-warn' : (appointment.status eq 'VISITED' ? 'tag-ok' : '')}">${appointment.statusText}</span>
            <c:if test="${loginUser.doctor and appointment.booked and empty medicalRecord}">
                <a class="btn btn-sm btn-primary" href="${ctx}/records/form?appointmentId=${appointment.id}">接诊并书写病历</a>
            </c:if>
            <a class="btn btn-sm" href="${ctx}/appointments">返回列表</a>
        </div>
    </div>
    <div class="card-body">
        <div class="detail-grid">
            <div class="detail-item">
                <div class="k">患者</div>
                <div class="v">
                    <a href="${ctx}/patients/view?id=${appointment.patientId}">${fn:escapeXml(appointment.patientName)}</a>
                    <span class="hint">（${appointment.patientGender}）</span>
                </div>
            </div>
            <div class="detail-item">
                <div class="k">接诊医生</div>
                <div class="v">${fn:escapeXml(appointment.doctorName)}</div>
            </div>
            <div class="detail-item">
                <div class="k">科室</div>
                <div class="v">${fn:escapeXml(appointment.deptName)}</div>
            </div>
            <div class="detail-item">
                <div class="k">就诊时间</div>
                <div class="v"><fmt:formatDate value="${appointment.appointDate}" pattern="yyyy-MM-dd"/> · ${appointment.timeSlot}</div>
            </div>
            <div class="detail-item">
                <div class="k">挂号费</div>
                <div class="v">￥<fmt:formatNumber value="${appointment.fee}" pattern="#,##0.00"/></div>
            </div>
            <div class="detail-item">
                <div class="k">当前状态</div>
                <div class="v">${appointment.statusText}</div>
            </div>
            <div class="detail-item" style="grid-column:1/-1;">
                <div class="k">主诉症状</div>
                <div class="v">${empty appointment.symptom ? '患者未填写主诉' : fn:escapeXml(appointment.symptom)}</div>
            </div>
        </div>
    </div>
</div>

<div class="form-grid" style="grid-template-columns:1.25fr 1fr;align-items:start;">
    <div class="card">
        <div class="card-head"><h3>关联业务</h3></div>
        <div class="card-body">
            <div class="detail-grid">
                <div class="detail-item">
                    <div class="k">患者档案</div>
                    <div class="v"><a href="${ctx}/patients/view?id=${appointment.patientId}">查看完整档案与既往记录</a></div>
                </div>
                <div class="detail-item">
                    <div class="k">收费记录</div>
                    <div class="v"><a href="${billUrl}">查看该患者收费单</a></div>
                </div>
                <div class="detail-item" style="grid-column:1/-1;">
                    <div class="k">门诊病历</div>
                    <div class="v">
                        <c:choose>
                            <c:when test="${not empty medicalRecord}">
                                <a href="${ctx}/records/view?id=${medicalRecord.id}">${fn:escapeXml(medicalRecord.diagnosis)}</a>
                                <div class="hint">记录于 <fmt:formatDate value="${medicalRecord.createTime}" pattern="yyyy-MM-dd HH:mm"/></div>
                            </c:when>
                            <c:otherwise>尚未生成病历</c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h3>处理提示</h3></div>
        <div class="card-body">
            <c:choose>
                <c:when test="${appointment.status eq 'BOOKED'}">
                    <div class="alert alert-warn" style="margin-bottom:0;">
                        <span>!</span>
                        <span>该挂号仍待就诊。医生可从本页进入接诊；如需取消，请回到挂号列表操作。</span>
                    </div>
                </c:when>
                <c:when test="${appointment.status eq 'VISITED'}">
                    <div class="alert alert-ok" style="margin-bottom:0;">
                        <span>✔</span>
                        <span>该挂号已完成接诊，可继续查看病历、处方和费用记录。</span>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="alert" style="margin-bottom:0;">
                        <span>·</span>
                        <span>该挂号已取消，仅保留历史记录。</span>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
