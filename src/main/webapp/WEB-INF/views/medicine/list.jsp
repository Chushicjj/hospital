<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="药品与库存"/>
<c:set var="pageHeading" value="药品与库存"/>
<c:set var="activeMenu" value="medicines"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>药品列表</h3>
        <c:if test="${loginUser.admin}">
            <a class="btn btn-primary" href="${ctx}/medicines/form">＋ 新增药品</a>
        </c:if>
    </div>
    <div class="card-body">
        <form class="filters" method="get" action="${ctx}/medicines">
            <div class="field grow">
                <label>关键字</label>
                <input type="text" name="keyword" value="${fn:escapeXml(param.keyword)}"
                       placeholder="药品名称 / 编码">
            </div>
            <div class="field">
                <label>分类</label>
                <select name="category">
                    <option value="">全部</option>
                    <c:forEach var="cat" items="${categories}">
                        <option value="${fn:escapeXml(cat)}" ${param.category eq cat ? 'selected' : ''}>${fn:escapeXml(cat)}</option>
                    </c:forEach>
                </select>
            </div>
            <div class="field">
                <label>库存状态</label>
                <select name="lowStock">
                    <option value="">全部</option>
                    <option value="1" ${param.lowStock eq '1' ? 'selected' : ''}>仅看库存预警</option>
                </select>
            </div>
            <div class="field"><button type="submit" class="btn btn-primary">查询</button></div>
            <div class="field"><a class="btn" href="${ctx}/medicines">重置</a></div>
        </form>
    </div>
    <div class="card-body tight">
        <div class="table-wrap">
            <table class="data">
                <thead>
                <tr><th>编码</th><th>药品</th><th>分类</th><th>单价</th><th>库存</th>
                    <th>预警线</th><th>状态</th><th>操作</th></tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${page.list}">
                    <tr>
                        <td>${fn:escapeXml(item.code)}</td>
                        <td><strong>${fn:escapeXml(item.name)}</strong>
                            <div class="hint">${fn:escapeXml(item.spec)} / ${fn:escapeXml(item.unit)}</div>
                        </td>
                        <td>${empty item.category ? '-' : fn:escapeXml(item.category)}</td>
                        <td class="num">￥<fmt:formatNumber value="${item.price}" pattern="#,##0.00"/></td>
                        <td>
                            <span class="${item.lowStock ? 'text-danger' : ''}" style="font-weight:600;">${item.stock}</span>
                            <span class="tag ${item.outOfStock ? 'tag-danger' : (item.lowStock ? 'tag-warn' : 'tag-ok')}">${item.stockText}</span>
                        </td>
                        <td>${item.warnStock}</td>
                        <td><span class="tag ${item.status == 1 ? 'tag-ok' : ''}">${item.status == 1 ? '在售' : '停用'}</span></td>
                        <td>
                            <div class="actions">
                                <c:if test="${loginUser.admin}">
                                    <a class="btn btn-sm" href="${ctx}/medicines/form?id=${item.id}">编辑</a>
                                    <form method="post" action="${ctx}/medicines/stock" style="display:inline">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <input type="number" name="stock" min="0" value="${item.stock}"
                                               style="width:76px;display:inline-block;padding:4px 6px;"
                                               title="填写盘点后的实际库存">
                                        <button type="submit" class="btn btn-sm">入库</button>
                                    </form>
                                    <form method="post" action="${ctx}/medicines/toggle" style="display:inline">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button type="submit" class="btn btn-sm">${item.status == 1 ? '停用' : '启用'}</button>
                                    </form>
                                    <form method="post" action="${ctx}/medicines/delete" style="display:inline"
                                          onsubmit="return confirm('确定删除该药品吗？已被处方引用的药品不能删除。');">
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
                    <tr><td colspan="8"><div class="empty"><div class="big">○</div>没有符合条件的药品</div></td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>
    <t:pagination page="${page}"/>
</div>

<%@ include file="../common/footer.jspf" %>
