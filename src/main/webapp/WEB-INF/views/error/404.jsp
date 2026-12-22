<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>404 · 页面不存在</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card" style="max-width:520px;">
        <div class="auth-head">
            <h1>404 页面不存在</h1>
            <p>您访问的地址可能已失效，或者链接输入有误。</p>
        </div>
        <div class="auth-body">
            <a class="btn btn-primary" href="${ctx}/dashboard">回到首页</a>
        </div>
    </div>
</div>
</body>
</html>
