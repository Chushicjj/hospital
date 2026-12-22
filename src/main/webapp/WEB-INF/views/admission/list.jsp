<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="住院管理"/>
<c:set var="pageHeading" value="${loginUser.patient ? '我的住院' : '住院管理'}"/>
<c:set var="activeMenu" value="admissions"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>住院记录</h3>
        <c:if test="${loginUser.admin or loginUser.role eq 'NURSE'}">
            <a class="btn btn-primary" href="${ctx}/admissions/form">＋ 入院登记</a>
        </c:if>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/admissions">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="患者姓名 / 床位号">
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
            <div class="field">
                <label>状态</label>
                <select name="status">
                    <option value="">全部</option>
                    <option value="IN_HOSPITAL" ${param.status eq 'IN_HOSPITAL' ? 'selected' : ''}>在院</option>
                    <option value="DISCHARGED" ${param.status eq 'DISCHARGED' ? 'selected' : ''}>已出院</option>
                </select>
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/admissions">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>患者</th><th>科室</th><th>主管医生</th><th>床位</th><th>入院诊断</th>
                    <th>入院时间</th><th>天数</th><th>押金</th><th>状态</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td><strong>${fn:escapeXml(item.patientName)}</strong></td>
                        <td>${fn:escapeXml(item.deptName)}</td>
                        <td>${fn:escapeXml(item.doctorName)}</td>
                        <td>${fn:escapeXml(item.bedNo)}</td>
                        <td style="max-width:180px;">${empty item.diagnosis ? '-' : fn:escapeXml(item.diagnosis)}</td>
                        <td><fmt:formatDate value="${item.admitTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                        <td>${item.days} 天</td>
                        <td class="num">￥<fmt:formatNumber value="${item.deposit}" pattern="#,##0.00"/></td>
                        <td><span class="tag ${item.inHospital ? 'tag-warn' : 'tag-ok'}">${item.statusText}</span></td>
                        <td>
                            <div class="actions">
                                <c:if test="${item.inHospital and (loginUser.admin or loginUser.role eq 'NURSE')}">
                                    <form method="post" action="${ctx}/admissions/discharge" style="display:inline"
                                          onsubmit="return confirm('确认办理出院吗？');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm btn-primary">办理出院</button>
                                    </form>
                                </c:if>
                                <c:if test="${loginUser.admin}">
                                    <form method="post" action="${ctx}/admissions/delete" style="display:inline"
                                          onsubmit="return confirm('确定删除该住院记录吗？');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm btn-danger">删除</button>
                                    </form>
                                </c:if>
                                <a class="btn btn-sm" href="${ctx}/bills?keyword=${fn:escapeXml(item.patientName)}">查看费用</a>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="10"><div class="empty"><div class="big">○</div>暂无住院记录</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
