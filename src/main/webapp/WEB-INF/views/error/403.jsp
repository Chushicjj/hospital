<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="target" value="${empty backUrl ? '/dashboard' : backUrl}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>403 · 无权访问</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card" style="max-width:520px;">
        <div class="auth-head">
            <h1>403 无权访问</h1>
            <p>${empty message ? '当前账号没有访问该功能的权限。' : fn:escapeXml(message)}</p>
        </div>
        <div class="auth-body">
            <div class="alert alert-warn">
                <span>!</span>
                <span>系统已拒绝本次请求：请确认账号角色，或数据是否属于本人。</span>
            </div>
            <a class="btn btn-primary" href="${ctx}${target}">返回上一页</a>
            <a class="btn" href="${ctx}/dashboard">回到首页</a>
        </div>
    </div>
</div>
</body>
</html>
