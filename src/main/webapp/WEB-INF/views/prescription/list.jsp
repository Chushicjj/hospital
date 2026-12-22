<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="处方管理"/>
<c:set var="pageHeading" value="${loginUser.patient ? '我的处方' : '处方管理'}"/>
<c:set var="activeMenu" value="prescriptions"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>处方检索</h3>
        <span class="hint">处方由医生在病历详情页开立，开方时自动扣减库存并生成待缴费用</span>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/prescriptions">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="患者姓名 / 诊断结论">
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/prescriptions">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>处方号</th><th>患者</th><th>医生</th><th>科室</th><th>诊断</th>
                    <th>金额</th><th>状态</th><th>开方时间</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td>#${item.id}</td>
                        <td>${fn:escapeXml(item.patientName)}</td>
                        <td>${fn:escapeXml(item.doctorName)}</td>
                        <td>${fn:escapeXml(item.deptName)}</td>
                        <td style="max-width:200px;">${fn:escapeXml(item.diagnosis)}</td>
                        <td class="num">￥<fmt:formatNumber value="${item.totalAmount}" pattern="#,##0.00"/></td>
                        <td><span class="tag ${item.dispensed ? 'tag-ok' : (item.refunded ? '' : 'tag-warn')}">${item.statusText}</span></td>
                        <td><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                        <td>
                            <div class="actions">
                                <a class="btn btn-sm" href="${ctx}/prescriptions/view?id=${item.id}">查看</a>
                                <c:if test="${item.status eq 'ISSUED' and not loginUser.patient}">
                                    <form method="post" action="${ctx}/prescriptions/dispense" style="display:inline"
                                          onsubmit="return confirm('确认已按处方发药？状态将变为已发药。');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm btn-primary">发药</button>
                                    </form>
                                </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="9"><div class="empty"><div class="big">○</div>暂无处方记录</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
