<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="收费管理"/>
<c:set var="pageHeading" value="${loginUser.patient ? '我的费用' : '收费管理'}"/>
<c:set var="activeMenu" value="bills"/>
<%@ include file="../common/header.jspf" %>

<c:if test="${not loginUser.patient}">
    <div class="stat-grid">
        <div class="stat accent">
            <div class="label">待缴金额</div>
            <div class="value">￥<fmt:formatNumber value="${unpaidAmount}" pattern="#,##0.00"/></div>
            <div class="hint">共 ${page.total} 条记录</div>
        </div>
        <div class="stat">
            <div class="label">已缴金额</div>
            <div class="value">￥<fmt:formatNumber value="${paidAmount}" pattern="#,##0.00"/></div>
            <div class="hint">含挂号、药费与住院押金</div>
        </div>
    </div>
</c:if>

<div class="card">
    <div class="card-head"><h3>收费单</h3></div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/bills">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="患者姓名 / 收费单号">
            </div>
            <div class="field">
                <label>业务类型</label>
                <select name="bizType">
                    <option value="">全部</option>
                    <option value="REG" ${param.bizType eq 'REG' ? 'selected' : ''}>挂号费</option>
                    <option value="PRESCRIPTION" ${param.bizType eq 'PRESCRIPTION' ? 'selected' : ''}>药费</option>
                    <option value="ADMISSION" ${param.bizType eq 'ADMISSION' ? 'selected' : ''}>住院押金</option>
                </select>
            </div>
            <div class="field">
                <label>状态</label>
                <select name="status">
                    <option value="">全部</option>
                    <option value="UNPAID" ${param.status eq 'UNPAID' ? 'selected' : ''}>待缴费</option>
                    <option value="PAID" ${param.status eq 'PAID' ? 'selected' : ''}>已缴费</option>
                    <option value="REFUNDED" ${param.status eq 'REFUNDED' ? 'selected' : ''}>已退费</option>
                    <option value="CANCELLED" ${param.status eq 'CANCELLED' ? 'selected' : ''}>已作废</option>
                </select>
            </div>
            <div class="field">
                <label>缴费日期</label>
                <input type="date" name="payDate" value="${fn:escapeXml(param.payDate)}">
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/bills">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>收费单号</th><th>患者</th><th>类型</th><th>金额</th><th>支付方式</th>
                    <th>状态</th><th>开单时间</th><th>缴费时间</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td>${fn:escapeXml(item.billNo)}</td>
                        <td>${fn:escapeXml(item.patientName)}</td>
                        <td>${item.bizTypeText}</td>
                        <td class="num">￥<fmt:formatNumber value="${item.amount}" pattern="#,##0.00"/></td>
                        <td>${item.payMethodText}</td>
                        <td><span class="tag ${item.unpaid ? 'tag-warn' : (item.status eq 'PAID' ? 'tag-ok' : '')}">${item.statusText}</span></td>
                        <td><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                        <td>
                            <c:choose>
                                <c:when test="${empty item.payTime}">-</c:when>
                                <c:otherwise><fmt:formatDate value="${item.payTime}" pattern="yyyy-MM-dd HH:mm"/></c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <div class="actions">
                                <c:if test="${item.unpaid and (loginUser.admin or loginUser.role eq 'NURSE')}">
                                    <form method="post" action="${ctx}/bills/pay" style="display:inline">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <select name="payMethod" style="width:92px;padding:4px 6px;display:inline-block;">
                                            <option value="CASH">现金</option>
                                            <option value="WECHAT">微信</option>
                                            <option value="ALIPAY">支付宝</option>
                                            <option value="CARD">银行卡</option>
                                        </select>
                                        <button type="submit" class="btn btn-sm btn-primary">收费</button>
                                    </form>
                                </c:if>
                                <c:if test="${item.status eq 'PAID' and loginUser.admin}">
                                    <form method="post" action="${ctx}/bills/refund" style="display:inline"
                                          onsubmit="return confirm('确认退费吗？该操作会记录操作人。');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm btn-danger">退费</button>
                                    </form>
                                </c:if>
                                <c:if test="${item.unpaid and loginUser.patient}">
                                    <span class="hint">请到收费窗口缴费</span>
                                </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="9"><div class="empty"><div class="big">○</div>暂无收费单</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
