<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="患者详情"/>
<c:set var="pageHeading" value="患者详情"/>
<c:set var="activeMenu" value="patients"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>${fn:escapeXml(patient.name)} 的档案</h3>
        <div style="display:flex;gap:8px;">
            <a class="btn btn-sm" href="${ctx}/appointments/form">为患者挂号</a>
            <a class="btn btn-sm" href="${ctx}/patients/form?id=${patient.id}">编辑档案</a>
            <a class="btn btn-sm" href="${ctx}/patients">返回列表</a>
        </div>
    </div>
    <div class="card-body" style="display:flex;gap:20px;flex-wrap:wrap;align-items:flex-start;">
        <div style="text-align:center;">
            <c:choose>
                <c:when test="${not empty patient.avatar}">
                    <img class="avatar" src="${ctx}/files/avatar?patientId=${patient.id}" alt="患者头像">
                </c:when>
                <c:otherwise>
                    <div class="avatar-ph">${fn:substring(patient.name, 0, 1)}</div>
                </c:otherwise>
            </c:choose>
            <form method="post" action="${ctx}/patients/avatar?id=${patient.id}"
                  enctype="multipart/form-data" style="margin-top:10px;">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="file" name="avatar" accept="image/*" required style="font-size:12px;width:170px;">
                <button type="submit" class="btn btn-sm" style="margin-top:6px;">上传头像</button>
            </form>
            <div class="hint">支持 jpg/png/gif，≤ 5MB</div>
        </div>
        <div style="flex:1;min-width:280px;">
            <div class="detail-grid">
                <div class="detail-item"><div class="k">姓名</div><div class="v">${fn:escapeXml(patient.name)}</div></div>
                <div class="detail-item"><div class="k">性别 / 年龄</div><div class="v">${patient.gender} · ${patient.age} 岁</div></div>
                <div class="detail-item"><div class="k">出生日期</div>
                    <div class="v"><fmt:formatDate value="${patient.birthDate}" pattern="yyyy-MM-dd"/></div></div>
                <div class="detail-item"><div class="k">身份证号</div><div class="v">${fn:escapeXml(patient.idCard)}</div></div>
                <div class="detail-item"><div class="k">手机号</div><div class="v">${fn:escapeXml(patient.phone)}</div></div>
                <div class="detail-item"><div class="k">血型</div>
                    <div class="v">${empty patient.bloodType ? '未登记' : fn:escapeXml(patient.bloodType)}</div></div>
                <div class="detail-item"><div class="k">过敏史</div>
                    <div class="v">${empty patient.allergy ? '无' : fn:escapeXml(patient.allergy)}</div></div>
                <div class="detail-item"><div class="k">自助账号</div>
                    <div class="v">${patient.hasAccount ? '已绑定' : '未绑定（现场建档）'}</div></div>
                <div class="detail-item" style="grid-column:1/-1;"><div class="k">联系地址</div>
                    <div class="v">${empty patient.address ? '-' : fn:escapeXml(patient.address)}</div></div>
                <div class="detail-item"><div class="k">建档时间</div>
                    <div class="v"><fmt:formatDate value="${patient.createTime}" pattern="yyyy-MM-dd HH:mm"/></div></div>
            </div>
        </div>
    </div>
</div>

<div class="card">
    <div class="card-head"><h3>挂号记录</h3></div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead><tr><th>医生</th><th>科室</th><th>就诊日期</th><th>时段</th><th>挂号费</th><th>状态</th><th>操作</th></tr></thead>
                <tbody>
                <c:forEach var="item" items="${appointments}">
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
                <c:if test="${empty appointments}">
                    <tr><td colspan="7"><div class="empty">暂无挂号记录</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
</div>

<div class="form-grid" style="grid-template-columns:1fr 1fr;align-items:start;">
    <div class="card">
        <div class="card-head"><h3>病历摘要</h3></div>
        <div class="card-body">
            <c:forEach var="item" items="${records}">
                <div style="padding:10px 0;border-bottom:1px dashed var(--line);">
                    <div style="font-weight:600;color:var(--ink);">
                        <a href="${ctx}/records/view?id=${item.id}">${fn:escapeXml(item.diagnosis)}</a>
                    </div>
                    <div class="hint"><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd"/>
                        · ${fn:escapeXml(item.doctorName)}（${fn:escapeXml(item.deptName)}）</div>
                </div>
            </c:forEach>
            <c:if test="${empty records}"><div class="empty">暂无病历</div></c:if>
        </div>
    </div>
    <div class="card">
        <div class="card-head"><h3>费用记录</h3></div>
        <div class="card-body">
            <c:forEach var="item" items="${bills}">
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
            <c:if test="${empty bills}"><div class="empty">暂无费用记录</div></c:if>
        </div>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
