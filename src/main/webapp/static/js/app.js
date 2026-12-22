/* =====================================================================
   仁和医院信息管理系统 —— 页面交互脚本
   仅使用原生 JS，不依赖任何第三方库
   ===================================================================== */
(function () {
    'use strict';

    var CTX = (document.body && document.body.getAttribute('data-ctx')) || '';

    /* ---------------- 患者联想搜索（挂号、住院登记） ---------------- */
    function initPatientPicker(inputId, hiddenId, resultId) {
        var input = document.getElementById(inputId);
        var hidden = document.getElementById(hiddenId);
        var result = document.getElementById(resultId);
        if (!input || !hidden || !result) {
            return;
        }
        var timer = null;
        // 提示文案由服务端渲染在 data-* 上，避免 JS 文件编码异常时出现乱码
        var emptyText = result.getAttribute('data-empty') || 'No match';
        var errorText = result.getAttribute('data-error') || 'Request failed';
        var selectedText = result.getAttribute('data-selected') || 'Selected: ';

        function render(list) {
            result.innerHTML = '';
            if (!list.length) {
                result.textContent = emptyText;
                return;
            }
            list.forEach(function (p) {
                var item = document.createElement('div');
                item.className = 'picker-item';
                item.innerHTML = '<strong></strong> <span class="hint"></span>';
                item.querySelector('strong').textContent = p.name;
                item.querySelector('.hint').textContent = p.label || p.phone;
                item.addEventListener('click', function () {
                    hidden.value = p.id;
                    input.value = p.name + '（' + p.phone + '）';
                    result.innerHTML = '';
                    var tag = document.createElement('span');
                    tag.className = 'tag tag-ok';
                    tag.textContent = selectedText + p.name;
                    result.appendChild(tag);
                });
                result.appendChild(item);
            });
        }

        input.addEventListener('input', function () {
            hidden.value = '';
            var keyword = input.value.trim();
            if (!keyword) {
                result.innerHTML = '';
                return;
            }
            clearTimeout(timer);
            timer = setTimeout(function () {
                fetch(CTX + '/api/patients?keyword=' + encodeURIComponent(keyword), {
                    headers: { 'X-Requested-With': 'XMLHttpRequest' }
                }).then(function (resp) {
                    if (resp.status === 401) {
                        window.location.href = CTX + '/login';
                        return [];
                    }
                    return resp.json();
                }).then(render).catch(function () {
                    result.textContent = errorText;
                });
            }, 250);
        });
    }

    /* ---------------- 科室 -> 医生 联动过滤 ---------------- */
    function initDeptDoctorFilter(deptId, doctorId) {
        var dept = document.getElementById(deptId);
        var doctor = document.getElementById(doctorId);
        if (!dept || !doctor) {
            return;
        }
        var allOptions = Array.prototype.slice.call(doctor.options);
        var textChoose = doctor.getAttribute('data-placeholder-choose') || 'Select';
        var textPickDept = doctor.getAttribute('data-placeholder-dept') || 'Select dept first';

        function refresh() {
            var selected = dept.value;
            doctor.innerHTML = '';
            var placeholder = document.createElement('option');
            placeholder.value = '';
            placeholder.textContent = selected ? textChoose : textPickDept;
            doctor.appendChild(placeholder);
            allOptions.forEach(function (opt) {
                if (!opt.value) {
                    return;
                }
                if (!selected || opt.getAttribute('data-dept') === selected) {
                    doctor.appendChild(opt.cloneNode(true));
                }
            });
        }
        dept.addEventListener('change', refresh);
        refresh();
    }

    /* ---------------- 处方药品行 ---------------- */
    window.addMedRow = function () {
        var template = document.getElementById('medicineTemplate');
        var rows = document.getElementById('medRows');
        if (!template || !rows) {
            return;
        }
        var qtyTitle = rows.getAttribute('data-qty-title') || 'Qty';
        var dosageHint = rows.getAttribute('data-dosage-placeholder') || '';
        var removeText = rows.getAttribute('data-remove-text') || 'Remove';

        var row = document.createElement('div');
        row.className = 'med-row';

        var select = document.createElement('select');
        select.name = 'medicineId';
        select.required = true;
        select.innerHTML = template.innerHTML;

        var qty = document.createElement('input');
        qty.type = 'number';
        qty.name = 'quantity';
        qty.min = '1';
        qty.max = '999';
        qty.value = '1';
        qty.required = true;
        qty.title = qtyTitle;

        var dosage = document.createElement('input');
        dosage.type = 'text';
        dosage.name = 'dosage';
        dosage.maxLength = 100;
        dosage.placeholder = dosageHint;

        var del = document.createElement('button');
        del.type = 'button';
        del.className = 'btn btn-sm btn-danger';
        del.textContent = removeText;
        del.addEventListener('click', function () {
            row.parentNode.removeChild(row);
            recalc();
        });

        select.addEventListener('change', recalc);
        qty.addEventListener('input', recalc);

        row.appendChild(select);
        row.appendChild(qty);
        row.appendChild(dosage);
        row.appendChild(del);
        rows.appendChild(row);
        recalc();
    };

    function recalc() {
        var total = 0;
        var rows = document.querySelectorAll('#medRows .med-row');
        Array.prototype.forEach.call(rows, function (row) {
            var select = row.querySelector('select');
            var qty = row.querySelector('input[name="quantity"]');
            if (!select || !select.value || !qty) {
                return;
            }
            var opt = select.options[select.selectedIndex];
            var price = parseFloat(opt.getAttribute('data-price') || '0');
            var count = parseInt(qty.value, 10);
            if (count > 0) {
                total += price * count;
            }
        });
        var label = document.getElementById('medTotal');
        if (label) {
            label.textContent = total.toFixed(2);
        }
    }

    /* ---------------- 用户名实时校验 ---------------- */
    function initUsernameCheck(inputId, hintId) {
        var input = document.getElementById(inputId);
        var hint = document.getElementById(hintId);
        if (!input || !hint) {
            return;
        }
        var textDefault = hint.getAttribute('data-hint') || hint.textContent;
        var textInvalid = hint.getAttribute('data-invalid') || 'Invalid';
        var textTaken = hint.getAttribute('data-taken') || 'Taken';
        var textOk = hint.getAttribute('data-ok') || 'Available';
        var timer = null;
        input.addEventListener('input', function () {
            var value = input.value.trim();
            clearTimeout(timer);
            if (!value) {
                hint.textContent = textDefault;
                hint.className = 'help';
                return;
            }
            timer = setTimeout(function () {
                fetch(CTX + '/api/username?username=' + encodeURIComponent(value), {
                    headers: { 'X-Requested-With': 'XMLHttpRequest' }
                }).then(function (resp) {
                    return resp.json();
                }).then(function (data) {
                    if (!data.valid) {
                        hint.textContent = textInvalid;
                        hint.className = 'err';
                    } else if (!data.available) {
                        hint.textContent = textTaken;
                        hint.className = 'err';
                    } else {
                        hint.textContent = textOk;
                        hint.className = 'help';
                    }
                }).catch(function () {
                    /* 网络异常时保持静默，提交时后端仍会校验 */
                });
            }, 300);
        });
    }

    /* ---------------- 首页数据刷新 ---------------- */
    function initDashboardRefresh(buttonId) {
        var btn = document.getElementById(buttonId);
        if (!btn) {
            return;
        }
        var textDefault = btn.getAttribute('data-default') || btn.textContent;
        var textLoading = btn.getAttribute('data-loading') || '...';
        var textSuccess = btn.getAttribute('data-success') || textDefault;
        var textError = btn.getAttribute('data-error') || textDefault;
        var autoSeconds = parseInt(btn.getAttribute('data-auto-seconds') || '0', 10);
        var loading = false;
        var resetTimer = null;

        function setText(id, value) {
            var el = document.getElementById(id);
            if (el && value !== undefined && value !== null) {
                el.textContent = String(value);
            }
        }

        function formatMoney(value) {
            var number = Number(value);
            if (!isFinite(number)) {
                number = 0;
            }
            return number.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
        }

        function element(tag, className, text) {
            var el = document.createElement(tag);
            el.className = className || '';
            if (text !== undefined && text !== null) {
                el.textContent = String(text);
            }
            return el;
        }

        function appendEmpty(container, text) {
            var empty = element('div', 'empty');
            empty.appendChild(element('div', 'big', '\u25cb'));
            empty.appendChild(document.createTextNode(text || ''));
            container.appendChild(empty);
        }

        function renderWeekly(items) {
            var chart = document.getElementById('weeklyChart');
            if (!chart || !Array.isArray(items)) {
                return;
            }
            chart.innerHTML = '';
            if (!items.length) {
                appendEmpty(chart, chart.getAttribute('data-empty'));
                setText('weeklyTotal', 0);
                return;
            }
            var max = 1;
            var total = 0;
            items.forEach(function (item) {
                var value = Math.max(0, Number(item.value) || 0);
                max = Math.max(max, value);
                total += value;
            });
            items.forEach(function (item, index) {
                var value = Math.max(0, Number(item.value) || 0);
                var col = element('a', 'bar-col' + (index === items.length - 1 ? ' is-today' : ''));
                col.href = CTX + '/appointments' + (item.date ? '?date=' + encodeURIComponent(item.date) : '');
                col.title = String(item.date || item.label || '') + ': ' + value;
                col.appendChild(element('span', 'bar-val', value));
                var bar = element('span', 'bar');
                bar.style.height = Math.round(value * 112 / max) + 'px';
                col.appendChild(bar);
                col.appendChild(element('span', 'bar-label', item.label || ''));
                chart.appendChild(col);
            });
            setText('weeklyTotal', total);
        }

        function renderDept(items) {
            var chart = document.getElementById('deptChart');
            if (!chart || !Array.isArray(items)) {
                return;
            }
            chart.innerHTML = '';
            if (!items.length) {
                appendEmpty(chart, chart.getAttribute('data-empty'));
                setText('deptTotal', 0);
                return;
            }
            var max = 1;
            var total = 0;
            items.forEach(function (item) {
                var value = Math.max(0, Number(item.value) || 0);
                max = Math.max(max, value);
                total += value;
            });
            items.forEach(function (item) {
                var value = Math.max(0, Number(item.value) || 0);
                var row = element('a', 'dept-bar');
                row.href = CTX + '/appointments' + (item.id !== undefined && item.id !== null
                    ? '?deptId=' + encodeURIComponent(item.id) : '');
                row.title = String(item.label || '') + ': ' + value;
                row.appendChild(element('span', 'dept-name', item.label || ''));
                var track = element('span', 'dept-track');
                var fill = element('span', 'dept-fill');
                fill.style.width = (value * 100 / max) + '%';
                track.appendChild(fill);
                row.appendChild(track);
                row.appendChild(element('span', 'dept-value', value));
                chart.appendChild(row);
            });
            setText('deptTotal', total);
        }

        function appendCell(row, value) {
            var cell = document.createElement('td');
            cell.textContent = value === undefined || value === null ? '' : String(value);
            row.appendChild(cell);
            return cell;
        }

        function renderRecent(items) {
            var body = document.getElementById('recentAppointmentsBody');
            if (!body || !Array.isArray(items)) {
                return;
            }
            body.innerHTML = '';
            if (!items.length) {
                var emptyRow = document.createElement('tr');
                var cell = document.createElement('td');
                cell.colSpan = 8;
                appendEmpty(cell, body.getAttribute('data-empty'));
                emptyRow.appendChild(cell);
                body.appendChild(emptyRow);
                return;
            }
            items.forEach(function (item) {
                var row = document.createElement('tr');
                var patientCell = appendCell(row, '');
                var patientLink = element('a', 'table-link', item.patientName);
                patientLink.href = CTX + '/appointments/view?id=' + encodeURIComponent(item.id);
                patientCell.appendChild(patientLink);
                appendCell(row, item.doctorName);
                appendCell(row, item.deptName);
                appendCell(row, item.appointDate);
                appendCell(row, item.timeSlot);
                var statusCell = document.createElement('td');
                var statusClass = item.status === 'BOOKED' ? 'tag-warn'
                    : (item.status === 'VISITED' ? 'tag-ok' : '');
                statusCell.appendChild(element('span', 'tag' + (statusClass ? ' ' + statusClass : ''), item.statusText));
                row.appendChild(statusCell);
                appendCell(row, item.createTime);
                var actionCell = appendCell(row, '');
                var detailLink = element('a', 'btn btn-sm', body.getAttribute('data-detail-text') || 'Details');
                detailLink.href = CTX + '/appointments/view?id=' + encodeURIComponent(item.id);
                actionCell.appendChild(detailLink);
                body.appendChild(row);
            });
        }

        function update(data) {
            setText('statToday', data.todayAppointments);
            setText('statTodayBooked', data.todayBookedAppointments);
            setText('taskTodayBooked', data.todayBookedAppointments);
            setText('statBooked', data.bookedAppointments);
            setText('statInHospital', data.inHospital);
            setText('statPatients', data.patientCount);
            if (data.unpaidAmount !== undefined) {
                setText('statUnpaid', formatMoney(data.unpaidAmount));
                setText('taskUnpaidAmount', formatMoney(data.unpaidAmount));
            }
            setText('statUnpaidCount', data.unpaidBills);
            setText('statUnpaidCountTask', data.unpaidBills);
            if (data.todayPaidAmount !== undefined) {
                setText('statTodayPaid', formatMoney(data.todayPaidAmount));
            }
            setText('statPrescriptions', data.prescriptionCount);
            setText('statDoctors', data.doctorCount);
            setText('statRecords', data.recordCount);
            setText('statLowStock', data.lowStockCount);
            var lowStock = document.getElementById('lowStockValue');
            if (lowStock && data.lowStockCount !== undefined) {
                lowStock.classList.toggle('text-danger', Number(data.lowStockCount) > 0);
            }
            setText('statTime', data.generatedAt);
            renderWeekly(data.weekly);
            renderDept(data.dept);
            renderRecent(data.recentAppointments);
        }

        function refresh(manual) {
            if (loading) {
                return;
            }
            loading = true;
            btn.disabled = true;
            btn.setAttribute('aria-busy', 'true');
            if (manual) {
                clearTimeout(resetTimer);
                btn.textContent = textLoading;
            }
            fetch(CTX + '/api/stats', {
                headers: { 'X-Requested-With': 'XMLHttpRequest' },
                credentials: 'same-origin',
                cache: 'no-store'
            }).then(function (resp) {
                if (resp.status === 401) {
                    window.location.href = CTX + '/login';
                    return null;
                }
                if (!resp.ok) {
                    throw new Error('HTTP ' + resp.status);
                }
                return resp.json();
            }).then(function (data) {
                if (!data) {
                    return;
                }
                update(data);
                if (manual) {
                    btn.textContent = textSuccess;
                } else if (btn.textContent === textError) {
                    btn.textContent = textDefault;
                }
            }).catch(function () {
                if (manual) {
                    btn.textContent = textError;
                }
            }).then(function () {
                loading = false;
                btn.disabled = false;
                btn.removeAttribute('aria-busy');
                if (manual && btn.textContent !== textError) {
                    resetTimer = setTimeout(function () {
                        btn.textContent = textDefault;
                    }, 1200);
                }
            });
        }

        btn.addEventListener('click', function () {
            refresh(true);
        });

        if (autoSeconds > 0) {
            var autoHint = document.getElementById('autoRefreshHint');
            if (autoHint) {
                autoHint.removeAttribute('hidden');
            }
            setInterval(function () {
                if (!document.hidden) {
                    refresh(false);
                }
            }, autoSeconds * 1000);
        }
    }

    /* ---------------- 初始化 ---------------- */
    document.addEventListener('DOMContentLoaded', function () {
        initUsernameCheck('username', 'usernameHint');
        initDashboardRefresh('refreshStats');

        // 提示信息 6 秒后自动淡出，避免一直占据版面
        Array.prototype.forEach.call(document.querySelectorAll('.alert'), function (alert) {
            setTimeout(function () {
                alert.style.transition = 'opacity .4s';
                alert.style.opacity = '0';
            }, 6000);
        });
    });

    window.initDashboardRefresh = initDashboardRefresh;
    window.initPatientPicker = initPatientPicker;
    window.initDeptDoctorFilter = initDeptDoctorFilter;
    window.recalcMedTotal = recalc;
})();
