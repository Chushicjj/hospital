<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 · 仁和医院信息管理系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card">
        <div class="auth-head">
            <h1>仁和医院信息管理系统</h1>
            <p>门诊 · 住院 · 药品 · 收费一体化管理</p>
        </div>
        <div class="auth-body">
            <c:if test="${not empty sessionScope.flashSuccess}">
                <div class="alert alert-ok"><span>✔</span><span>${fn:escapeXml(sessionScope.flashSuccess)}</span></div>
                <c:remove var="flashSuccess" scope="session"/>
            </c:if>
            <c:if test="${not empty sessionScope.flashError}">
                <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(sessionScope.flashError)}</span></div>
                <c:remove var="flashError" scope="session"/>
            </c:if>
            <c:if test="${not empty error}">
                <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
            </c:if>

            <form method="post" action="${ctx}/login" autocomplete="off">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <div class="field">
                    <label for="username">用户名</label>
                    <input type="text" id="username" name="username"
                           value="${fn:escapeXml(not empty param.username ? param.username : rememberUsername)}"
                           placeholder="请输入用户名" required maxlength="20" autofocus>
                </div>
                <div class="field">
                    <label for="password">密码</label>
                    <input type="password" id="password" name="password" placeholder="请输入密码"
                           required maxlength="32">
                </div>
                <div class="field remember-field">
                    <label class="remember-label">
                        <input type="checkbox" name="remember" value="1" ${rememberChecked ? 'checked' : ''}>
                        <span>记住用户名（Cookie 保存 7 天，下次自动回填）</span>
                    </label>
                </div>
                <div class="field">
                    <label for="captcha">验证码</label>
                    <div class="captcha-row">
                        <input type="text" id="captcha" name="captcha" placeholder="不区分大小写"
                               required maxlength="4" autocomplete="off">
                        <img id="captchaImg" src="${ctx}/captcha" alt="验证码" title="点击刷新"
                             onclick="this.src='${ctx}/captcha?t=' + new Date().getTime();">
                    </div>
                </div>
                <button type="submit" class="btn btn-primary">登 录</button>
            </form>

            <div class="demo-accounts">
                演示账号（密码均为 123456）：<br>
                管理员 admin ／ 医生 zhangwei、lina ／ 护士 wangfang ／ 患者 patient01
            </div>
        </div>
        <div class="auth-foot">
            <a href="${ctx}/register">患者自助注册</a> ·
            <a href="${ctx}/forgot">忘记密码</a>
        </div>
    </div>
</div>
</body>
</html>
