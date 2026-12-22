<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="员工账号"/>
<c:set var="pageHeading" value="员工账号管理"/>
<c:set var="activeMenu" value="users"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>账号检索</h3>
        <a class="btn btn-primary" href="${ctx}/users/form">＋ 新建账号</a>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/users">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="用户名 / 姓名 / 手机号">
            </div>
            <div class="field">
                <label>角色</label>
                <select name="role">
                    <option value="">全部</option>
                    <c:forEach var="entry" items="${roleNames}">
                        <option value="${entry.key}" ${param.role eq entry.key ? 'selected' : ''}>${entry.value}</option>
                    </c:forEach>
                </select>
            </div>
            <div class="field">
                <label>状态</label>
                <select name="status">
                    <option value="">全部</option>
                    <option value="1" ${param.status eq '1' ? 'selected' : ''}>正常</option>
                    <option value="0" ${param.status eq '0' ? 'selected' : ''}>已禁用</option>
                </select>
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/users">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>用户名</th><th>姓名</th><th>角色</th><th>科室</th><th>手机号</th>
                    <th>状态</th><th>最近登录</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td>${fn:escapeXml(item.username)}</td>
                        <td>${fn:escapeXml(item.realName)}</td>
                        <td><span class="tag">${item.roleName}</span></td>
                        <td>${empty item.deptName ? '-' : fn:escapeXml(item.deptName)}</td>
                        <td>${empty item.phone ? '-' : fn:escapeXml(item.phone)}</td>
                        <td><span class="tag ${item.status == 1 ? 'tag-ok' : 'tag-danger'}">${item.statusText}</span></td>
                        <td>
                            <c:choose>
                                <c:when test="${empty item.lastLogin}">从未登录</c:when>
                                <c:otherwise><fmt:formatDate value="${item.lastLogin}" pattern="yyyy-MM-dd HH:mm"/></c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <div class="actions">
                                <a class="btn btn-sm" href="${ctx}/users/form?id=${item.id}">编辑</a>
                                <form method="post" action="${ctx}/users/toggle" style="display:inline">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="id" value="${item.id}">
                                    <button type="submit" class="btn btn-sm">${item.status == 1 ? '禁用' : '启用'}</button>
                                </form>
                                <form method="post" action="${ctx}/users/reset" style="display:inline"
                                      onsubmit="return confirm('重置后原密码立即失效，确定继续吗？');">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="id" value="${item.id}">
                                    <button type="submit" class="btn btn-sm">重置密码</button>
                                </form>
                                <form method="post" action="${ctx}/users/delete" style="display:inline"
                                      onsubmit="return confirm('确定删除该账号吗？此操作不可恢复。');">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="id" value="${item.id}">
                                    <button type="submit" class="btn btn-sm btn-danger">删除</button>
                                </form>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="8"><div class="empty"><div class="big">○</div>没有符合条件的账号</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
