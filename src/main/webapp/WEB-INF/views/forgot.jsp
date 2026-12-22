<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="method" value="${empty method ? 'email' : method}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>找回密码 · 仁和医院</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261222-1">
</head>
<body>
<div class="auth-wrap">
    <div class="auth-card">
        <div class="auth-head">
            <h1>找回密码</h1>
            <p>通过邮箱、密保问题或预留手机号校验身份后，系统重置为随机密码</p>
        </div>
        <div class="auth-body">
            <c:if test="${not empty error}">
                <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
            </c:if>
            <c:if test="${not empty newPassword}">
                <div class="alert alert-ok">
                    <span>✔</span>
                    <span>${fn:escapeXml(info)}，新密码：<strong>${fn:escapeXml(newPassword)}</strong>，
                          请登录后立即到「个人中心」修改。</span>
                </div>
            </c:if>
            <c:if test="${empty newPassword}">
                <form method="post" action="${ctx}/forgot" autocomplete="off" id="forgotForm">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <div class="field">
                        <label>找回方式</label>
                        <div class="method-tabs">
                            <label class="method-tab">
                                <input type="radio" name="method" value="email" ${method eq 'email' ? 'checked' : ''}>
                                <span>邮箱验证</span>
                            </label>
                            <label class="method-tab">
                                <input type="radio" name="method" value="question" ${method eq 'question' ? 'checked' : ''}>
                                <span>密保问题</span>
                            </label>
                            <label class="method-tab">
                                <input type="radio" name="method" value="phone" ${method eq 'phone' ? 'checked' : ''}>
                                <span>预留手机号</span>
                            </label>
                        </div>
                    </div>
                    <div class="field">
                        <label for="forgotUsername">用户名</label>
                        <input type="text" id="forgotUsername" name="username" required maxlength="20"
                               value="${fn:escapeXml(param.username)}" placeholder="请输入要找回的账号">
                    </div>

                    <div class="field method-block" data-method="email" style="${method eq 'email' ? '' : 'display:none'}">
                        <label for="forgotEmail">账号预留邮箱</label>
                        <input type="email" id="forgotEmail" name="email" maxlength="100"
                               value="${fn:escapeXml(param.email)}" placeholder="例如 admin@renhe.com">
                        <span class="help">需与「个人中心」中登记的电子邮箱一致</span>
                    </div>

                    <div class="field method-block" data-method="question" style="${method eq 'question' ? '' : 'display:none'}">
                        <label>密保问题</label>
                        <div id="questionBox" class="question-box">
                            <c:choose>
                                <c:when test="${not empty securityQuestion}">${fn:escapeXml(securityQuestion)}</c:when>
                                <c:otherwise>输入用户名后自动显示该账号的密保问题</c:otherwise>
                            </c:choose>
                        </div>
                        <label for="forgotAnswer" style="margin-top:10px;">密保答案</label>
                        <input type="text" id="forgotAnswer" name="answer" maxlength="50"
                               placeholder="请输入密保答案" autocomplete="off">
                        <span class="help">答案会自动去除前后空格，并与库中的加盐哈希比对</span>
                    </div>

                    <div class="field method-block" data-method="phone" style="${method eq 'phone' ? '' : 'display:none'}">
                        <label for="forgotPhone">预留手机号</label>
                        <input type="tel" id="forgotPhone" name="phone" maxlength="11"
                               value="${fn:escapeXml(param.phone)}" placeholder="账号预留的手机号">
                    </div>

                    <div class="field">
                        <label for="forgotCaptcha">图形验证码</label>
                        <div class="captcha-row">
                            <input type="text" id="forgotCaptcha" name="captcha" placeholder="不区分大小写"
                                   required maxlength="4" autocomplete="off">
                            <img id="forgotCaptchaImg" src="${ctx}/captcha" alt="验证码" title="点击刷新"
                                 onclick="this.src='${ctx}/captcha?t=' + new Date().getTime();">
                        </div>
                        <span class="help">每次找回均需输入验证码；连续失败 5 次将锁定 15 分钟</span>
                    </div>

                    <button type="submit" class="btn btn-primary">重置密码</button>
                </form>
            </c:if>
        </div>
        <div class="auth-foot"><a href="${ctx}/login">返回登录</a></div>
    </div>
</div>
<script>
(function () {
    var CTX = '${ctx}';
    var form = document.getElementById('forgotForm');
    if (!form) { return; }
    var radios = form.querySelectorAll('input[name="method"]');
    var blocks = form.querySelectorAll('.method-block');
    var usernameInput = document.getElementById('forgotUsername');
    var questionBox = document.getElementById('questionBox');

    function currentMethod() {
        for (var i = 0; i < radios.length; i++) {
            if (radios[i].checked) { return radios[i].value; }
        }
        return 'email';
    }

    function loadQuestion() {
        var username = usernameInput.value.replace(/^\s+|\s+$/g, '');
        if (!username) {
            questionBox.textContent = '请先输入用户名';
            return;
        }
        questionBox.textContent = '正在查询密保问题...';
        fetch(CTX + '/api/security-question?username=' + encodeURIComponent(username), {
            headers: {'Accept': 'application/json'}
        }).then(function (res) { return res.json(); }).then(function (data) {
            if (data.message) {
                questionBox.textContent = data.message;
            } else {
                questionBox.textContent = data.found ? data.question
                        : '该账号未设置密保问题，请改用邮箱或手机号找回';
            }
        }).catch(function () {
            questionBox.textContent = '查询失败，请稍后重试';
        });
    }

    function sync() {
        var method = currentMethod();
        for (var i = 0; i < blocks.length; i++) {
            blocks[i].style.display = blocks[i].getAttribute('data-method') === method ? '' : 'none';
        }
        if (method === 'question') {
            loadQuestion();
        }
    }

    for (var i = 0; i < radios.length; i++) {
        radios[i].addEventListener('change', sync);
    }
    usernameInput.addEventListener('blur', function () {
        if (currentMethod() === 'question') { loadQuestion(); }
    });
    sync();
})();
</script>
</body>
</html>
