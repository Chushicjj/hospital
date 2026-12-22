<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="科室管理"/>
<c:set var="pageHeading" value="科室管理"/>
<c:set var="activeMenu" value="departments"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>科室列表</h3>
        <c:if test="${loginUser.admin}">
            <a class="btn btn-primary" href="${ctx}/departments/form">＋ 新增科室</a>
        </c:if>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/departments">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="科室名称 / 编码 / 位置">
            </div>
            <div class="field">
                <label>状态</label>
                <select name="status">
                    <option value="">全部</option>
                    <option value="1" ${param.status eq '1' ? 'selected' : ''}>启用</option>
                    <option value="0" ${param.status eq '0' ? 'selected' : ''}>停用</option>
                </select>
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/departments">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>编码</th><th>科室名称</th><th>位置</th><th>电话</th><th>在岗医生</th>
                    <th>状态</th><th>创建时间</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td>${fn:escapeXml(item.code)}</td>
                        <td><strong>${fn:escapeXml(item.name)}</strong>
                            <c:if test="${not empty item.description}">
                                <div class="hint">${fn:escapeXml(item.description)}</div>
                            </c:if>
                        </td>
                        <td>${empty item.location ? '-' : fn:escapeXml(item.location)}</td>
                        <td>${empty item.phone ? '-' : fn:escapeXml(item.phone)}</td>
                        <td>${item.doctorCount} 人</td>
                        <td><span class="tag ${item.enabled ? 'tag-ok' : 'tag-danger'}">${item.enabled ? '启用' : '停用'}</span></td>
                        <td><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd"/></td>
                        <td>
                            <div class="actions">
                                <c:if test="${loginUser.admin}">
                                    <a class="btn btn-sm" href="${ctx}/departments/form?id=${item.id}">编辑</a>
                                    <form method="post" action="${ctx}/departments/toggle" style="display:inline">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm">${item.enabled ? '停用' : '启用'}</button>
                                    </form>
                                    <form method="post" action="${ctx}/departments/delete" style="display:inline"
                                          onsubmit="return confirm('确定删除该科室吗？已有业务数据的科室将无法删除。');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm btn-danger">删除</button>
                                    </form>
                                </c:if>
                                <c:if test="${not loginUser.admin}"><span class="hint">仅管理员可维护</span></c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="8"><div class="empty"><div class="big">○</div>没有符合条件的科室</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
