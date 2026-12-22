<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="医生管理"/>
<c:set var="pageHeading" value="医生管理"/>
<c:set var="activeMenu" value="doctors"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>医生列表</h3>
        <c:if test="${loginUser.admin}">
            <a class="btn btn-primary" href="${ctx}/doctors/form">＋ 新增医生</a>
        </c:if>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/doctors">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="姓名 / 擅长 / 登录名">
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
                    <option value="1" ${param.status eq '1' ? 'selected' : ''}>在岗</option>
                    <option value="0" ${param.status eq '0' ? 'selected' : ''}>停诊</option>
                </select>
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/doctors">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>姓名</th><th>科室</th><th>职称</th><th>擅长领域</th><th>挂号费</th>
                    <th>登录名</th><th>状态</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td><strong>${fn:escapeXml(item.realName)}</strong>
                            <div class="hint">${empty item.phone ? '' : fn:escapeXml(item.phone)}</div>
                        </td>
                        <td>${fn:escapeXml(item.deptName)}</td>
                        <td>${fn:escapeXml(item.title)}</td>
                        <td>${empty item.specialty ? '-' : fn:escapeXml(item.specialty)}</td>
                        <td class="num">￥<fmt:formatNumber value="${item.regFee}" pattern="#,##0.00"/></td>
                        <td>${fn:escapeXml(item.username)}</td>
                        <td><span class="tag ${item.enabled ? 'tag-ok' : 'tag-danger'}">${item.enabled ? '在岗' : '停诊'}</span></td>
                        <td>
                            <div class="actions">
                                <a class="btn btn-sm" href="${ctx}/appointments?doctorId=${item.id}">挂号记录</a>
                                <c:if test="${loginUser.admin}">
                                    <a class="btn btn-sm" href="${ctx}/doctors/form?id=${item.id}">编辑</a>
                                    <form method="post" action="${ctx}/doctors/toggle" style="display:inline">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm">${item.enabled ? '停诊' : '恢复'}</button>
                                    </form>
                                    <form method="post" action="${ctx}/doctors/delete" style="display:inline"
                                          onsubmit="return confirm('删除医生将同时删除其登录账号，确定继续吗？');">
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
                    <tr><td colspan="8"><div class="empty"><div class="big">○</div>没有符合条件的医生</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
