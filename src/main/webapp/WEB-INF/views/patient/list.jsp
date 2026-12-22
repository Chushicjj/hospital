<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="患者档案"/>
<c:set var="pageHeading" value="患者档案"/>
<c:set var="activeMenu" value="patients"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>档案检索</h3>
        <a class="btn btn-primary" href="${ctx}/patients/form">＋ 新建档案</a>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/patients">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="姓名 / 手机号 / 身份证号">
            </div>
            <div class="field">
                <label>性别</label>
                <select name="gender">
                    <option value="">全部</option>
                    <option value="男" ${param.gender eq '男' ? 'selected' : ''}>男</option>
                    <option value="女" ${param.gender eq '女' ? 'selected' : ''}>女</option>
                </select>
            </div>
            <div class="field">
                <label>账号状态</label>
                <select name="hasAccount">
                    <option value="">全部</option>
                    <option value="1" ${param.hasAccount eq '1' ? 'selected' : ''}>已注册自助账号</option>
                    <option value="0" ${param.hasAccount eq '0' ? 'selected' : ''}>现场建档</option>
                </select>
            </div>
            <div class="field">
                <button type="submit" class="btn btn-primary">查询</button>
            </div>
            <div class="field">
                <a class="btn" href="${ctx}/patients">重置</a>
            </div>
        </form>
    </div>

    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr>
                    <th>姓名</th><th>性别 / 年龄</th><th>身份证号</th><th>手机号</th>
                    <th>血型</th><th>过敏史</th><th>建档时间</th><th>操作</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td><strong>${fn:escapeXml(item.name)}</strong>
                            <c:if test="${item.hasAccount}"><span class="tag tag-info">已注册</span></c:if>
                        </td>
                        <td>${item.gender} · ${item.age} 岁</td>
                        <td>${fn:escapeXml(item.idCardMasked)}</td>
                        <td>${fn:escapeXml(item.phone)}</td>
                        <td>${empty item.bloodType ? '-' : fn:escapeXml(item.bloodType)}</td>
                        <td>${empty item.allergy ? '-' : fn:escapeXml(item.allergy)}</td>
                        <td><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd"/></td>
                        <td>
                            <div class="actions">
                                <a class="btn btn-sm" href="${ctx}/patients/view?id=${item.id}">详情</a>
                                <a class="btn btn-sm" href="${ctx}/patients/form?id=${item.id}">编辑</a>
                                <c:if test="${loginUser.admin}">
                                    <form method="post" action="${ctx}/patients/delete" style="display:inline"
                                          onsubmit="return confirm('删除后不可恢复，确定删除该患者档案吗？');">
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
                    <tr>
                        <td colspan="8">
                            <div class="empty">
                                <div class="big">○</div>
                                没有符合条件的患者档案
                                <div class="hint">可以调整检索条件，或<a href="${ctx}/patients/form">新建一条档案</a></div>
                            </div>
                        </td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
