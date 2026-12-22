<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="病历管理"/>
<c:set var="pageHeading" value="${loginUser.patient ? '我的病历' : '病历管理'}"/>
<c:set var="activeMenu" value="records"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>病历检索</h3>
        <span class="hint">病历由接诊医生在挂号单上书写，不能在此直接新建</span>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/records">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="患者姓名 / 诊断结论">
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/records">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>患者</th><th>性别 / 年龄</th><th>接诊医生</th><th>科室</th>
                    <th>诊断结论</th><th>就诊时间</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td><strong>${fn:escapeXml(item.patientName)}</strong></td>
                        <td>${item.patientGender} · ${item.patientAge} 岁</td>
                        <td>${fn:escapeXml(item.doctorName)}</td>
                        <td>${fn:escapeXml(item.deptName)}</td>
                        <td style="max-width:260px;">${fn:escapeXml(item.diagnosis)}</td>
                        <td><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                        <td>
                            <div class="actions">
                                <a class="btn btn-sm" href="${ctx}/records/view?id=${item.id}">查看</a>
                                <c:if test="${loginUser.doctor}">
                                    <a class="btn btn-sm" href="${ctx}/records/form?id=${item.id}">编辑</a>
                                </c:if>
                                <c:if test="${loginUser.admin}">
                                    <form method="post" action="${ctx}/records/delete" style="display:inline"
                                          onsubmit="return confirm('确定删除该病历吗？已开处方的病历不能删除。');">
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
                    <tr><td colspan="7"><div class="empty"><div class="big">○</div>暂无病历记录</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
