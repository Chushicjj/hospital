<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="target" value="${empty backUrl ? '/dashboard' : backUrl}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>操作未完成 · 仁和医院</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card" style="max-width:560px;">
        <div class="auth-head">
            <h1>操作未完成</h1>
            <p>系统已拦截本次操作，数据没有被修改</p>
        </div>
        <div class="auth-body">
            <div class="alert alert-error">
                <span>✖</span>
                <span>${empty message ? '请求无法处理，请检查填写内容。' : fn:escapeXml(message)}</span>
            </div>
            <a class="btn btn-primary" href="${ctx}${target}">返回并修改</a>
            <a class="btn" href="${ctx}/dashboard">回到首页</a>
        </div>
    </div>
</div>
</body>
</html>
