<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="我的首页"/>
<c:set var="pageHeading" value="我的就诊概览"/>
<c:set var="activeMenu" value="dashboard"/>
<%@ include file="common/header.jspf" %>

<c:choose>
    <c:when test="${empty patient}">
        <div class="alert alert-warn">
            <span>!</span>
            <span>当前账号还没有关联患者档案，请携带身份证到门诊服务台建档，或联系管理员处理。</span>
        </div>
    </c:when>
    <c:otherwise>
        <div class="card">
            <div class="card-body" style="display:flex;gap:18px;align-items:center;flex-wrap:wrap;">
                <c:choose>
                    <c:when test="${not empty patient.avatar}">
                        <img class="avatar" src="${ctx}/files/avatar?patientId=${patient.id}" alt="头像">
                    </c:when>
                    <c:otherwise>
                        <div class="avatar-ph">${fn:substring(patient.name, 0, 1)}</div>
                    </c:otherwise>
                </c:choose>
                <div style="flex:1;min-width:240px;">
                    <div style="font-size:18px;font-weight:700;color:var(--ink);">
                        ${fn:escapeXml(patient.name)}
                        <span class="tag">${patient.gender} · ${patient.age} 岁</span>
                    </div>
                    <div class="hint">
                        身份证：${fn:escapeXml(patient.idCardMasked)} ／ 手机：${fn:escapeXml(patient.phone)}
                        ／ 血型：${empty patient.bloodType ? '未登记' : fn:escapeXml(patient.bloodType)}
                    </div>
                    <div class="hint">过敏史：${empty patient.allergy ? '无' : fn:escapeXml(patient.allergy)}</div>
                </div>
                <div style="display:flex;gap:8px;">
                    <a class="btn btn-primary" href="${ctx}/appointments/form">在线挂号</a>
                    <a class="btn" href="${ctx}/patients/form">修改档案</a>
                </div>
            </div>
        </div>

        <div class="card">
            <div class="card-head"><h3>我的挂号</h3><a class="btn btn-sm" href="${ctx}/appointments">查看全部</a></div>
            <div class="card-body tight">
                <div class="table-wrap">
                    <table class="data">
                        <thead><tr><th>医生</th><th>科室</th><th>就诊日期</th><th>时段</th><th>费用</th><th>状态</th><th>操作</th></tr></thead>
                        <tbody>
                        <c:forEach var="item" items="${myAppointments}">
                            <tr>
                                <td>${fn:escapeXml(item.doctorName)}</td>
                                <td>${fn:escapeXml(item.deptName)}</td>
                                <td><fmt:formatDate value="${item.appointDate}" pattern="yyyy-MM-dd"/></td>
                                <td>${item.timeSlot}</td>
                                <td class="num">￥<fmt:formatNumber value="${item.fee}" pattern="#,##0.00"/></td>
                                <td><span class="tag ${item.status eq 'BOOKED' ? 'tag-warn' : (item.status eq 'VISITED' ? 'tag-ok' : '')}">${item.statusText}</span></td>
                                <td><a class="btn btn-sm" href="${ctx}/appointments/view?id=${item.id}">详情</a></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty myAppointments}">
                            <tr><td colspan="7"><div class="empty"><div class="big">○</div>还没有挂号记录，<a href="${ctx}/appointments/form">现在去挂号</a></div></td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <div class="form-grid" style="grid-template-columns:1fr 1fr;align-items:start;">
            <div class="card">
                <div class="card-head"><h3>最近病历</h3><a class="btn btn-sm" href="${ctx}/records">查看全部</a></div>
                <div class="card-body">
                    <c:forEach var="item" items="${myRecords}">
                        <div style="padding:10px 0;border-bottom:1px dashed var(--line);">
                            <div style="font-weight:600;color:var(--ink);">${fn:escapeXml(item.diagnosis)}</div>
                            <div class="hint">
                                <fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd"/> ·
                                ${fn:escapeXml(item.doctorName)}（${fn:escapeXml(item.deptName)}）
                            </div>
                        </div>
                    </c:forEach>
                    <c:if test="${empty myRecords}">
                        <div class="empty"><div class="big">○</div>暂无病历</div>
                    </c:if>
                </div>
            </div>

            <div class="card">
                <div class="card-head"><h3>最近费用</h3><a class="btn btn-sm" href="${ctx}/bills">查看全部</a></div>
                <div class="card-body">
                    <c:forEach var="item" items="${myBills}">
                        <div style="display:flex;justify-content:space-between;gap:10px;padding:10px 0;border-bottom:1px dashed var(--line);">
                            <div>
                                <div style="font-weight:600;color:var(--ink);">${item.bizTypeText}</div>
                                <div class="hint">${item.billNo}</div>
                            </div>
                            <div style="text-align:right;">
                                <div style="font-weight:600;">￥<fmt:formatNumber value="${item.amount}" pattern="#,##0.00"/></div>
                                <span class="tag ${item.unpaid ? 'tag-warn' : (item.status eq 'PAID' ? 'tag-ok' : '')}">${item.statusText}</span>
                            </div>
                        </div>
                    </c:forEach>
                    <c:if test="${empty myBills}">
                        <div class="empty"><div class="big">○</div>暂无费用记录</div>
                    </c:if>
                </div>
            </div>
        </div>
    </c:otherwise>
</c:choose>

<%@ include file="common/footer.jspf" %>
