<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="page" required="true" type="com.hospital.util.PageResult" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    分页组件：只负责渲染“共 N 条 / 上一页 / 页码 / 下一页”，
    链接会保留当前除 pageNo 之外的全部查询条件（关键字、状态、日期等），
    因此翻页不会丢失筛选条件。
--%>
<c:set var="base" value="${pageContext.request.contextPath}${pageContext.request.servletPath}"/>
<div class="pager">
    <div>
        共 <strong>${page.total}</strong> 条
        <c:if test="${page.total > 0}">，当前第 ${page.startRow}-${page.endRow} 条</c:if>
        ，第 ${page.pageNo}/${page.totalPages} 页
    </div>
    <div class="pages">
        <c:url var="firstUrl" value="${base}">
            <c:forEach var="entry" items="${paramValues}">
                <c:if test="${entry.key ne 'pageNo'}">
                    <c:forEach var="v" items="${entry.value}">
                        <c:param name="${entry.key}" value="${v}"/>
                    </c:forEach>
                </c:if>
            </c:forEach>
            <c:param name="pageNo" value="1"/>
        </c:url>
        <c:url var="prevUrl" value="${base}">
            <c:forEach var="entry" items="${paramValues}">
                <c:if test="${entry.key ne 'pageNo'}">
                    <c:forEach var="v" items="${entry.value}">
                        <c:param name="${entry.key}" value="${v}"/>
                    </c:forEach>
                </c:if>
            </c:forEach>
            <c:param name="pageNo" value="${page.prevPage}"/>
        </c:url>
        <c:url var="nextUrl" value="${base}">
            <c:forEach var="entry" items="${paramValues}">
                <c:if test="${entry.key ne 'pageNo'}">
                    <c:forEach var="v" items="${entry.value}">
                        <c:param name="${entry.key}" value="${v}"/>
                    </c:forEach>
                </c:if>
            </c:forEach>
            <c:param name="pageNo" value="${page.nextPage}"/>
        </c:url>

        <a class="${page.hasPrev ? '' : 'disabled'}" href="${firstUrl}">首页</a>
        <a class="${page.hasPrev ? '' : 'disabled'}" href="${prevUrl}">上一页</a>

        <c:set var="startNo" value="${page.pageNo - 2 < 1 ? 1 : page.pageNo - 2}"/>
        <c:set var="endNo" value="${startNo + 4 > page.totalPages ? page.totalPages : startNo + 4}"/>
        <c:set var="startNo" value="${endNo - 4 < 1 ? 1 : endNo - 4}"/>

        <c:forEach var="i" begin="${startNo}" end="${endNo}">
            <c:choose>
                <c:when test="${i eq page.pageNo}">
                    <span class="cur">${i}</span>
                </c:when>
                <c:otherwise>
                    <c:url var="pageUrl" value="${base}">
                        <c:forEach var="entry" items="${paramValues}">
                            <c:if test="${entry.key ne 'pageNo'}">
                                <c:forEach var="v" items="${entry.value}">
                                    <c:param name="${entry.key}" value="${v}"/>
                                </c:forEach>
                            </c:if>
                        </c:forEach>
                        <c:param name="pageNo" value="${i}"/>
                    </c:url>
                    <a href="${pageUrl}">${i}</a>
                </c:otherwise>
            </c:choose>
        </c:forEach>

        <a class="${page.hasNext ? '' : 'disabled'}" href="${nextUrl}">下一页</a>
    </div>
</div>
