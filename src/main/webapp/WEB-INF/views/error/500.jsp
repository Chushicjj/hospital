<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>500 · 系统繁忙</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card" style="max-width:540px;">
        <div class="auth-head">
            <h1>500 系统繁忙</h1>
            <p>服务端处理出现异常，已记录日志，页面不会显示任何堆栈细节。</p>
        </div>
        <div class="auth-body">
            <div class="alert alert-error">
                <span>✖</span>
                <span>请稍后重试；若持续出现，请把下面的编号提供给管理员以便定位。</span>
            </div>
            <p class="hint">异常编号：<strong>${empty requestId ? '-' : fn:escapeXml(requestId)}</strong></p>
            <a class="btn btn-primary" href="${ctx}/dashboard">回到首页</a>
        </div>
    </div>
</div>
</body>
</html>
