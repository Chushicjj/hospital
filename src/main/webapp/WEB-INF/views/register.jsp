<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>患者注册 · 仁和医院</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card" style="max-width:560px;">
        <div class="auth-head">
            <h1>患者自助注册</h1>
            <p>注册后可查询自己的挂号、病历、处方与费用</p>
        </div>
        <div class="auth-body">
            <c:if test="${not empty error}">
                <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
            </c:if>
            <form method="post" action="${ctx}/register" autocomplete="off" id="registerForm">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <div class="form-grid">
                    <div class="field">
                        <label>用户名 <span class="req">*</span></label>
                        <input type="text" name="username" id="username" required maxlength="20"
                               value="${fn:escapeXml(form.username)}" placeholder="4~20 位字母或数字">
                        <span class="help" id="usernameHint" data-hint="用于登录，注册后不可修改"
                              data-invalid="需为 4~20 位字母、数字或下划线"
                              data-taken="该用户名已被占用"
                              data-ok="用户名可用">用于登录，注册后不可修改</span>
                    </div>
                    <div class="field">
                        <label>密码 <span class="req">*</span></label>
                        <input type="password" name="password" required minlength="6" maxlength="32"
                               placeholder="6~32 位">
                    </div>
                    <div class="field">
                        <label>确认密码 <span class="req">*</span></label>
                        <input type="password" name="confirmPassword" required minlength="6" maxlength="32">
                    </div>
                    <div class="field">
                        <label>姓名 <span class="req">*</span></label>
                        <input type="text" name="name" required maxlength="20"
                               value="${fn:escapeXml(form.name)}">
                    </div>
                    <div class="field">
                        <label>性别</label>
                        <select name="gender">
                            <option value="男" ${form.gender eq '女' ? '' : 'selected'}>男</option>
                            <option value="女" ${form.gender eq '女' ? 'selected' : ''}>女</option>
                        </select>
                    </div>
                    <div class="field">
                        <label>出生日期 <span class="req">*</span></label>
                        <input type="date" name="birthDate" required value="${fn:escapeXml(form.birthDate)}">
                    </div>
                    <div class="field">
                        <label>手机号 <span class="req">*</span></label>
                        <input type="tel" name="phone" required maxlength="11" pattern="1[3-9][0-9]{9}"
                               value="${fn:escapeXml(form.phone)}" placeholder="11 位手机号">
                    </div>
                    <div class="field">
                        <label>电子邮箱</label>
                        <input type="email" name="email" maxlength="100"
                               value="${fn:escapeXml(form.email)}" placeholder="选填，用于找回密码">
                    </div>
                    <div class="field">
                        <label>身份证号 <span class="req">*</span></label>
                        <input type="text" name="idCard" required maxlength="18"
                               value="${fn:escapeXml(form.idCard)}" placeholder="18 位身份证号">
                    </div>
                    <div class="field full">
                        <label>联系地址</label>
                        <input type="text" name="address" maxlength="200"
                               value="${fn:escapeXml(form.address)}">
                    </div>
                </div>
                <div class="form-actions">
                    <button type="submit" class="btn btn-primary">提交注册</button>
                    <a class="btn" href="${ctx}/login">返回登录</a>
                </div>
            </form>
        </div>
    </div>
</div>
<script src="${ctx}/static/js/app.js?v=20261222-1"></script>
</body>
</html>
