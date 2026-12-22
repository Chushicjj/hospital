<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="挂号管理"/>
<c:set var="pageHeading" value="${loginUser.patient ? '我的挂号' : '挂号管理'}"/>
<c:set var="activeMenu" value="appointments"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>挂号单检索</h3>
        <a class="btn btn-primary" href="${ctx}/appointments/form">＋ 新增挂号</a>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/appointments">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="患者姓名 / 医生姓名">
            </div>
            <div class="field">
                <label>就诊日期</label>
                <input type="date" name="date" value="${fn:escapeXml(param.date)}">
            </div>
            <c:if test="${not loginUser.patient}">
                <div class="field">
                    <label>医生</label>
                    <select name="doctorId">
                        <option value="">全部</option>
                        <c:forEach var="doc" items="${doctors}">
                            <option value="${doc.id}" ${param.doctorId eq doc.id ? 'selected' : ''}>
                                ${fn:escapeXml(doc.realName)}（${fn:escapeXml(doc.deptName)}）
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>科室</label>
                    <select name="deptId">
                        <option value="">全部</option>
                        <c:forEach var="dept" items="${departments}">
                            <option value="${dept.id}" ${param.deptId eq dept.id ? 'selected' : ''}>${fn:escapeXml(dept.name)}</option>
                        </c:forEach>
                    </select>
                </div>
            </c:if>
            <div class="field">
                <label>状态</label>
                <select name="status">
                    <option value="">全部</option>
                    <option value="BOOKED" ${param.status eq 'BOOKED' ? 'selected' : ''}>待就诊</option>
                    <option value="VISITED" ${param.status eq 'VISITED' ? 'selected' : ''}>已就诊</option>
                    <option value="CANCELLED" ${param.status eq 'CANCELLED' ? 'selected' : ''}>已取消</option>
                </select>
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/appointments">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>患者</th><th>医生</th><th>科室</th><th>就诊日期</th><th>时段</th>
                    <th>挂号费</th><th>状态</th><th>主诉</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td>${fn:escapeXml(item.patientName)}
                            <span class="hint">${item.patientGender}</span></td>
                        <td>${fn:escapeXml(item.doctorName)}</td>
                        <td>${fn:escapeXml(item.deptName)}</td>
                        <td><fmt:formatDate value="${item.appointDate}" pattern="yyyy-MM-dd"/></td>
                        <td>${item.timeSlot}</td>
                        <td class="num">￥<fmt:formatNumber value="${item.fee}" pattern="#,##0.00"/></td>
                        <td><span class="tag ${item.status eq 'BOOKED' ? 'tag-warn' : (item.status eq 'VISITED' ? 'tag-ok' : '')}">${item.statusText}</span></td>
                        <td class="hint" style="max-width:200px;">${empty item.symptom ? '-' : fn:escapeXml(item.symptom)}</td>
                        <td>
                            <div class="actions">
                                <a class="btn btn-sm" href="${ctx}/appointments/view?id=${item.id}">详情</a>
                                <c:if test="${loginUser.doctor and item.booked}">
                                    <a class="btn btn-sm btn-primary" href="${ctx}/records/form?appointmentId=${item.id}">接诊</a>
                                </c:if>
                                <c:if test="${item.booked}">
                                    <form method="post" action="${ctx}/appointments/cancel" style="display:inline"
                                          onsubmit="return confirm('确定取消该挂号吗？');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm">取消</button>
                                    </form>
                                </c:if>
                                <c:if test="${loginUser.admin}">
                                    <form method="post" action="${ctx}/appointments/delete" style="display:inline"
                                          onsubmit="return confirm('确定删除该挂号记录吗？');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm btn-danger">删除</button>
                                    </form>
                                </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="9"><div class="empty"><div class="big">○</div>
                        没有符合条件的挂号单，<a href="${ctx}/appointments/form">去挂号</a></div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
