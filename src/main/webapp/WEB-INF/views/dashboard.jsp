<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="门诊工作台"/>
<c:set var="pageHeading" value="门诊工作台"/>
<c:set var="activeMenu" value="dashboard"/>
<%@ include file="common/header.jspf" %>

<div class="workbench-head">
    <div>
        <h3>今日工作</h3>
        <p>${todayText} · 点击卡片、图表或记录可查看对应明细</p>
    </div>
    <div class="workbench-refresh">
        <div class="refresh-meta">
            <span>更新于 <strong id="statTime">${statTime}</strong></span>
            <span id="autoRefreshHint" hidden>每 60 秒自动更新</span>
        </div>
        <button type="button" class="btn btn-sm" id="refreshStats" aria-live="polite"
                data-default="刷新数据" data-loading="正在刷新..." data-success="已刷新"
                data-error="刷新失败，点击重试" data-auto-seconds="60">刷新数据</button>
    </div>
</div>

<div class="kpi-grid">
    <a class="kpi-card" href="${ctx}/appointments?date=${today}">
        <span class="kpi-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M8 3v4M16 3v4M3 10h18"/></svg>
        </span>
        <span class="kpi-label">今日挂号</span>
        <strong class="kpi-value" id="statToday">${stats.todayAppointments}</strong>
        <span class="kpi-foot">今日待就诊 <strong id="statTodayBooked">${stats.todayBookedAppointments}</strong> 人</span>
        <span class="kpi-more">查看今日明细</span>
    </a>
    <a class="kpi-card kpi-warn" href="${ctx}/appointments?status=BOOKED">
        <span class="kpi-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 3"/></svg>
        </span>
        <span class="kpi-label">全部待就诊</span>
        <strong class="kpi-value" id="statBooked">${stats.bookedAppointments}</strong>
        <span class="kpi-foot">含今日及后续预约</span>
        <span class="kpi-more">查看待处理</span>
    </a>
    <a class="kpi-card kpi-danger" href="${ctx}/bills?status=UNPAID">
        <span class="kpi-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none"><path d="M6 3h12v18l-2-1.5L14 21l-2-1.5L10 21l-2-1.5L6 21z"/><path d="M9 8h6M9 12h6"/></svg>
        </span>
        <span class="kpi-label">待缴费用</span>
        <strong class="kpi-value">￥<span id="statUnpaid"><fmt:formatNumber value="${stats.unpaidAmount}" pattern="#,##0.00"/></span></strong>
        <span class="kpi-foot"><strong id="statUnpaidCount">${stats.unpaidBills}</strong> 张待缴费单据</span>
        <span class="kpi-more">进入收费窗口</span>
    </a>
    <a class="kpi-card kpi-ok" href="${ctx}/bills?status=PAID&amp;payDate=${today}">
        <span class="kpi-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none"><path d="M4 7h16v10H4z"/><path d="M8 11h.01M16 13h.01M4 10h16"/></svg>
        </span>
        <span class="kpi-label">今日实收</span>
        <strong class="kpi-value">￥<span id="statTodayPaid"><fmt:formatNumber value="${stats.todayPaidAmount}" pattern="#,##0.00"/></span></strong>
        <span class="kpi-foot">含挂号、药费与住院押金</span>
        <span class="kpi-more">查看缴费明细</span>
    </a>
</div>

<div class="workbench-layout">
    <div class="workbench-main">
        <section class="card work-card">
            <div class="card-head">
                <div>
                    <h3>近 7 天挂号趋势</h3>
                    <div class="hint">点击日期查看当天挂号单</div>
                </div>
                <span class="card-total">共 <strong id="weeklyTotal">${stats.weeklyTotal}</strong> 单</span>
            </div>
            <div class="card-body">
                <div class="chart-bars" id="weeklyChart" data-empty="暂无近 7 天挂号数据">
                    <c:forEach var="item" items="${stats.weeklyVisits}" varStatus="loop">
                        <a class="bar-col ${loop.last ? 'is-today' : ''}"
                           href="${ctx}/appointments?date=${item.date}"
                           aria-label="查看 ${item.date} 的挂号明细">
                            <span class="bar-val">${item.value}</span>
                            <span class="bar" style="height:${item.value * 112 / stats.weeklyMax}px"
                                  title="${item.date}：${item.value} 单"></span>
                            <span class="bar-label">${item.label}</span>
                        </a>
                    </c:forEach>
                    <c:if test="${empty stats.weeklyVisits}">
                        <div class="empty"><div class="big">○</div>暂无近 7 天挂号数据</div>
                    </c:if>
                </div>
            </div>
        </section>

        <section class="card work-card recent-card">
            <div class="card-head">
                <div>
                    <h3>最近挂号</h3>
                    <div class="hint">最新 5 条预约，点击可查看完整挂号单</div>
                </div>
                <a class="btn btn-sm" href="${ctx}/appointments">全部挂号</a>
            </div>
            <div class="card-body tight">
                <div class="table-wrap">
                    <table class="data work-table">
                        <thead>
                        <tr>
                            <th>患者</th><th>医生</th><th>科室</th><th>就诊日期</th><th>时段</th><th>状态</th><th>挂号时间</th><th>操作</th>
                        </tr>
                        </thead>
                        <tbody id="recentAppointmentsBody" data-empty="暂无挂号记录" data-detail-text="详情">
                        <c:forEach var="item" items="${stats.recentAppointments}">
                            <tr>
                                <td><a class="table-link" href="${ctx}/appointments/view?id=${item.id}">${fn:escapeXml(item.patientName)}</a></td>
                                <td>${fn:escapeXml(item.doctorName)}</td>
                                <td>${fn:escapeXml(item.deptName)}</td>
                                <td><fmt:formatDate value="${item.appointDate}" pattern="yyyy-MM-dd"/></td>
                                <td>${item.timeSlot}</td>
                                <td>
                                    <span class="tag ${item.status eq 'BOOKED' ? 'tag-warn' : (item.status eq 'VISITED' ? 'tag-ok' : '')}">${item.statusText}</span>
                                </td>
                                <td><fmt:formatDate value="${item.createTime}" pattern="MM-dd HH:mm"/></td>
                                <td><a class="btn btn-sm" href="${ctx}/appointments/view?id=${item.id}">详情</a></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty stats.recentAppointments}">
                            <tr><td colspan="8"><div class="empty"><div class="big">○</div>暂无挂号记录</div></td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </section>
    </div>

    <aside class="workbench-side">
        <section class="card work-card">
            <div class="card-head compact"><h3>今日待办</h3></div>
            <div class="task-list">
                <a class="task-item" href="${ctx}/appointments?status=BOOKED&amp;date=${today}">
                    <span class="task-dot warn"></span>
                    <span class="task-text"><strong>今日待接诊</strong><small>安排今日候诊顺序</small></span>
                    <strong class="task-count" id="taskTodayBooked">${stats.todayBookedAppointments}</strong>
                </a>
                <a class="task-item" href="${ctx}/bills?status=UNPAID">
                    <span class="task-dot danger"></span>
                    <span class="task-text"><strong>待缴费单据</strong><small><span id="statUnpaidCountTask">${stats.unpaidBills}</span> 张单据</small></span>
                    <strong class="task-count">￥<span id="taskUnpaidAmount"><fmt:formatNumber value="${stats.unpaidAmount}" pattern="#,##0.00"/></span></strong>
                </a>
                <a class="task-item" href="${ctx}/admissions?status=IN_HOSPITAL">
                    <span class="task-dot info"></span>
                    <span class="task-text"><strong>在院患者</strong><small>床位与出院办理</small></span>
                    <strong class="task-count" id="statInHospital">${stats.inHospital}</strong>
                </a>
                <a class="task-item" href="${ctx}/medicines?lowStock=1">
                    <span class="task-dot danger"></span>
                    <span class="task-text"><strong>库存预警</strong><small>需要及时补货</small></span>
                    <strong class="task-count ${stats.lowStockCount > 0 ? 'text-danger' : ''}" id="lowStockValue"><span id="statLowStock">${stats.lowStockCount}</span></strong>
                </a>
            </div>
        </section>

        <section class="card work-card">
            <div class="card-head compact"><h3>快捷操作</h3></div>
            <div class="card-body quick-body">
                <div class="quick-grid">
                    <c:choose>
                        <c:when test="${loginUser.doctor}">
                            <a class="quick-action" href="${ctx}/appointments?status=BOOKED&amp;date=${today}">
                                <strong>待我接诊</strong><span>进入今日候诊列表</span>
                            </a>
                            <a class="quick-action" href="${ctx}/records">
                                <strong>我的病历</strong><span>查看和补充病历</span>
                            </a>
                            <a class="quick-action" href="${ctx}/prescriptions">
                                <strong>我的处方</strong><span>跟踪处方状态</span>
                            </a>
                            <a class="quick-action" href="${ctx}/patients">
                                <strong>患者档案</strong><span>查询既往就诊记录</span>
                            </a>
                        </c:when>
                        <c:otherwise>
                            <a class="quick-action primary" href="${ctx}/appointments/form">
                                <strong>新增挂号</strong><span>为患者创建预约</span>
                            </a>
                            <a class="quick-action" href="${ctx}/patients/form">
                                <strong>患者建档</strong><span>登记基础档案</span>
                            </a>
                            <a class="quick-action" href="${ctx}/bills?status=UNPAID">
                                <strong>收费结算</strong><span>处理待缴费单据</span>
                            </a>
                            <a class="quick-action" href="${ctx}/admissions/form">
                                <strong>入院登记</strong><span>安排床位与押金</span>
                            </a>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </section>

        <section class="card work-card">
            <div class="card-head compact">
                <div>
                    <h3>本月科室分布</h3>
                    <div class="hint">点击科室查看挂号单</div>
                </div>
                <span class="card-total">共 <strong id="deptTotal">${stats.deptTotal}</strong> 单</span>
            </div>
            <div class="card-body">
                <div id="deptChart" data-empty="本月还没有挂号记录">
                    <c:choose>
                        <c:when test="${empty stats.deptStats}">
                            <div class="empty"><div class="big">○</div>本月还没有挂号记录</div>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="item" items="${stats.deptStats}">
                                <a class="dept-bar" href="${ctx}/appointments?deptId=${item.id}">
                                    <span class="dept-name">${fn:escapeXml(item.label)}</span>
                                    <span class="dept-track" title="查看 ${fn:escapeXml(item.label)} 明细">
                                        <span class="dept-fill" style="width:${item.value * 100 / stats.deptMax}%"></span>
                                    </span>
                                    <span class="dept-value">${item.value}</span>
                                </a>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </section>
    </aside>
</div>

<div class="resource-strip">
    <a class="resource-item" href="${ctx}/patients">
        <span>患者档案</span><strong id="statPatients">${stats.patientCount}</strong><small>查看档案</small>
    </a>
    <a class="resource-item" href="${ctx}/doctors?status=1">
        <span>在岗医生</span><strong id="statDoctors">${stats.doctorCount}</strong><small>排班详情</small>
    </a>
    <a class="resource-item" href="${ctx}/records">
        <span>累计病历</span><strong id="statRecords">${stats.recordCount}</strong><small>病历检索</small>
    </a>
    <a class="resource-item" href="${ctx}/prescriptions">
        <span>累计处方</span><strong id="statPrescriptions">${stats.prescriptionCount}</strong><small>处方列表</small>
    </a>
</div>

<%@ include file="common/footer.jspf" %>
