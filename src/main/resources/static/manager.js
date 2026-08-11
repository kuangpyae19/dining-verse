document.addEventListener("DOMContentLoaded", initializeManager);

const API = {
    profile: "/api/auth/me",
    heartbeat: "/api/auth/heartbeat",
    logout: "/api/auth/logout",
    summary: "/api/manager/summary",
    analytics: "/api/manager/analytics",
    payments: "/api/manager/payments",
    staff: "/api/manager/staff",
    waiterPerformance: "/api/manager/performance/waiters",
    kitchenPerformance: "/api/manager/performance/kitchen",
    categories: "/api/manager/categories",
    menuItems: "/api/manager/menu-items",
    menuImages: "/api/manager/menu-images",
    tables: "/api/manager/tables"
};

const VIEW_META = {
    overview: ["OPERATIONS OVERVIEW", "Overview"],
    sales: ["FINANCIAL ANALYTICS", "Sales Analytics"],
    performance: ["TEAM RESULTS", "Staff Performance"],
    menu: ["CATALOG CONTROL", "Menu Management"],
    tables: ["FLOOR CONTROL", "Table Management"],
    payments: ["FINANCIAL AUDIT", "Payment History"],
    staff: ["ACCOUNT STATUS", "Staff Management"]
};

const state = {
    activeView: "overview",
    salesPeriod: "TODAY",
    performancePeriod: "TODAY",
    performanceTab: "waiter",
    analytics: null,
    performanceAnalytics: null,
    staff: [],
    waiterPerformance: [],
    kitchenPerformance: [],
    categories: [],
    menuItems: [],
    tables: []
};

const $ = (id) => document.getElementById(id);
let toastTimer = null;

async function initializeManager() {
    setDefaultDates();
    bindEvents();
    renderProfile(readStoredUser());
    await loadProfile();
    switchView("overview");

    window.setInterval(() => refreshActiveView(false), 30000);
    window.setInterval(sendHeartbeat, 60000);
}

function bindEvents() {
    document.querySelectorAll("[data-view]").forEach((button) => {
        button.addEventListener("click", () => switchView(button.dataset.view));
    });

    document.querySelectorAll("[data-goto]").forEach((button) => {
        button.addEventListener("click", () => switchView(button.dataset.goto));
    });

    $("refreshButton").addEventListener("click", () => refreshActiveView(true));
    $("mobileMenuButton").addEventListener("click", openSidebar);
    $("mobileMoreButton").addEventListener("click", openSidebar);
    $("sidebarBackdrop").addEventListener("click", closeSidebar);

    $("profileButton").addEventListener("click", (event) => {
        event.stopPropagation();
        $("profileMenu").classList.toggle("show");
        $("profileButton").setAttribute("aria-expanded", $("profileMenu").classList.contains("show"));
    });
    document.addEventListener("click", (event) => {
        if (!event.target.closest(".profile-wrapper")) {
            $("profileMenu").classList.remove("show");
            $("profileButton").setAttribute("aria-expanded", "false");
        }
    });
    $("logoutButton").addEventListener("click", logout);

    document.querySelectorAll('[data-period-group="sales"] button').forEach((button) => {
        button.addEventListener("click", () => {
            state.salesPeriod = button.dataset.period;
            setActivePeriodButtons("sales", state.salesPeriod);
            updateConditionalInputs("sales", state.salesPeriod);
            loadSales(true);
        });
    });
    document.querySelectorAll('[data-period-group="performance"] button').forEach((button) => {
        button.addEventListener("click", () => {
            state.performancePeriod = button.dataset.period;
            setActivePeriodButtons("performance", state.performancePeriod);
            updateConditionalInputs("performance", state.performancePeriod);
            loadPerformance(true);
        });
    });
    $("salesDate").addEventListener("change", () => loadSales(true));
    $("salesMonth").addEventListener("change", () => loadSales(true));
    $("performanceDate").addEventListener("change", () => loadPerformance(true));
    $("performanceMonth").addEventListener("change", () => loadPerformance(true));

    document.querySelectorAll("[data-performance-tab]").forEach((button) => {
        button.addEventListener("click", () => {
            state.performanceTab = button.dataset.performanceTab;
            renderPerformanceTab();
        });
    });

    $("menuSearch").addEventListener("input", renderMenuItems);
    $("menuCategoryFilter").addEventListener("change", renderMenuItems);
    $("menuStatusFilter").addEventListener("change", renderMenuItems);
    $("addMenuButton").addEventListener("click", () => openMenuDialog());
    $("saveMenuButton").addEventListener("click", saveMenuItem);
    $("managerMenuGrid").addEventListener("click", handleMenuAction);
    $("menuItemImageUrl").addEventListener("input", updateMenuPreview);
    $("menuItemImageFile").addEventListener("change", previewSelectedFile);

    $("addTableButton").addEventListener("click", () => openTableDialog());
    $("saveTableButton").addEventListener("click", saveTable);
    $("managerTablesTable").addEventListener("click", handleTableAction);

    $("paymentApplyButton").addEventListener("click", () => loadPayments(true));

    $("addStaffButton").addEventListener("click", () => openStaffDialog());
    $("saveStaffButton").addEventListener("click", saveStaff);
    $("staffTable").addEventListener("click", handleStaffAction);
}

function setDefaultDates() {
    const today = new Date();
    const todayText = localDateValue(today);
    const monthText = todayText.slice(0, 7);
    $("salesDate").value = todayText;
    $("performanceDate").value = todayText;
    $("salesMonth").value = monthText;
    $("performanceMonth").value = monthText;

    const from = new Date(today);
    from.setDate(from.getDate() - 30);
    $("paymentFrom").value = localDateValue(from);
    $("paymentTo").value = todayText;
    updateConditionalInputs("sales", state.salesPeriod);
    updateConditionalInputs("performance", state.performancePeriod);
}

function switchView(viewName) {
    if (!VIEW_META[viewName]) return;
    state.activeView = viewName;

    document.querySelectorAll(".workspace").forEach((view) => {
        view.classList.toggle("active", view.id === `view-${viewName}`);
    });
    document.querySelectorAll(".nav-item[data-view]").forEach((button) => {
        button.classList.toggle("active", button.dataset.view === viewName);
    });
    document.querySelectorAll(".mobile-bottom-nav [data-view]").forEach((button) => {
        button.classList.toggle("active", button.dataset.view === viewName);
    });

    $("viewEyebrow").textContent = VIEW_META[viewName][0];
    $("viewTitle").textContent = VIEW_META[viewName][1];
    closeSidebar();
    refreshActiveView(true);
}

async function refreshActiveView(showLoading) {
    const loaders = {
        overview: loadOverview,
        sales: loadSales,
        performance: loadPerformance,
        menu: loadMenuManagement,
        tables: loadTableManagement,
        payments: loadPayments,
        staff: loadStaffManagement
    };
    const loader = loaders[state.activeView];
    if (!loader) return;

    $("refreshButton").disabled = true;
    try {
        await loader(showLoading);
        setConnection(true);
    } catch (error) {
        setConnection(false);
        showToast(error.message, "error");
    } finally {
        $("refreshButton").disabled = false;
    }
}

async function loadOverview(showLoading) {
    if (showLoading) {
        $("overviewWaiters").innerHTML = loadingState("Loading waiter performance...");
        $("overviewKitchen").innerHTML = loadingState("Loading kitchen performance...");
    }
    const today = localDateValue(new Date());
    const query = `?from=${today}&to=${today}`;
    const results = await Promise.allSettled([
        apiFetch(API.summary),
        apiFetch(API.waiterPerformance + query),
        apiFetch(API.kitchenPerformance + query),
        apiFetch(API.staff)
    ]);

    const summary = fulfilledValue(results[0], {});
    state.waiterPerformance = fulfilledValue(results[1], []);
    state.kitchenPerformance = fulfilledValue(results[2], []);
    state.staff = fulfilledValue(results[3], []);

    $("overviewSales").textContent = money(summary.todaySales);
    $("overviewBills").textContent = summary.paidBillCount ?? 0;
    $("overviewUnpaid").textContent = summary.unpaidOrderCount ?? 0;
    $("overviewOnline").textContent = summary.onlineStaffCount ?? 0;
    renderOverviewRankings();
}

function renderOverviewRankings() {
    $("overviewWaiters").innerHTML = rankingRows(
        state.waiterPerformance.slice(0, 5),
        (item) => item.waiterName,
        (item) => `${item.creditPoints} order${item.creditPoints === 1 ? "" : "s"}`,
        (item) => `${item.creditPoints} pts`
    );
    $("overviewKitchen").innerHTML = rankingRows(
        state.kitchenPerformance.slice(0, 5),
        (item) => item.kitchenName,
        (item) => `${item.creditPoints} completed`,
        (item) => `${item.creditPoints} pts`
    );
}

function rankingRows(rows, nameGetter, detailGetter, scoreGetter) {
    if (!rows.length) return '<div class="empty-state">No performance data for today.</div>';
    return rows.map((item, index) => `
        <div class="ranking-row">
            <span class="rank-number">${index + 1}</span>
            <div><strong>${escapeHtml(nameGetter(item) || "Unknown")}</strong><small>${escapeHtml(detailGetter(item))}</small></div>
            <span class="ranking-score">${escapeHtml(scoreGetter(item))}</span>
        </div>
    `).join("");
}

async function loadSales(showLoading) {
    if (showLoading) {
        $("topItemsList").innerHTML = loadingState("Loading sales analytics...");
    }
    const analytics = await apiFetch(buildAnalyticsUrl(state.salesPeriod, "sales"));
    state.analytics = analytics;
    renderSalesAnalytics(analytics);

    const payments = await apiFetch(`${API.payments}?from=${analytics.startDate}&to=${analytics.endDate}`);
    renderPaymentRows($("salesPaymentsTable"), payments.slice(0, 8), 6);
}

function renderSalesAnalytics(data) {
    $("salesTotal").textContent = money(data.totalSales);
    $("salesBillCount").textContent = data.paidBillCount ?? 0;
    $("salesAverageBill").textContent = money(data.averageBill);
    $("salesOrderCount").textContent = data.paidOrderCount ?? 0;
    $("salesPeriodLabel").textContent = data.label || data.period;
    $("topItemsPeriodLabel").textContent = data.label || data.period;
    renderLineChart(data.trend || []);
    renderPieChart(data.categorySales || []);
    renderTopItems(data.itemSales || []);
}

function renderLineChart(points) {
    const svg = $("salesLineChart");
    const empty = $("lineChartEmpty");
    const footer = $("salesChartFooter");
    const rows = Array.isArray(points) ? points.map((point) => ({
        label: point.label || point.key,
        sales: Number(point.sales || 0),
        billCount: Number(point.billCount || 0)
    })) : [];
    const maxSales = Math.max(0, ...rows.map((row) => row.sales));

    if (!rows.length || maxSales <= 0) {
        svg.innerHTML = "";
        empty.classList.add("show");
        footer.textContent = "No paid sales were recorded for this period.";
        return;
    }
    empty.classList.remove("show");

    const width = 900;
    const height = 320;
    const pad = {left: 62, right: 26, top: 22, bottom: 48};
    const chartWidth = width - pad.left - pad.right;
    const chartHeight = height - pad.top - pad.bottom;
    const x = (index) => pad.left + (rows.length === 1 ? chartWidth / 2 : index * chartWidth / (rows.length - 1));
    const y = (value) => pad.top + chartHeight - (value / maxSales) * chartHeight;
    const path = rows.map((row, index) => `${index ? "L" : "M"}${x(index).toFixed(2)},${y(row.sales).toFixed(2)}`).join(" ");
    const area = `${path} L${x(rows.length - 1)},${pad.top + chartHeight} L${x(0)},${pad.top + chartHeight} Z`;

    const grid = Array.from({length: 5}, (_, index) => {
        const ratio = index / 4;
        const gridY = pad.top + chartHeight - ratio * chartHeight;
        return `<line class="chart-grid-line" x1="${pad.left}" y1="${gridY}" x2="${width - pad.right}" y2="${gridY}"></line>
            <text class="chart-axis-label" x="${pad.left - 10}" y="${gridY + 4}" text-anchor="end">${escapeHtml(compactMoney(maxSales * ratio))}</text>`;
    }).join("");

    const labelStep = Math.max(1, Math.ceil(rows.length / 8));
    const labels = rows.map((row, index) => {
        if (index % labelStep !== 0 && index !== rows.length - 1) return "";
        return `<text class="chart-axis-label" x="${x(index)}" y="${height - 17}" text-anchor="middle">${escapeHtml(row.label)}</text>`;
    }).join("");

    const circles = rows.map((row, index) => `<circle class="chart-point" cx="${x(index)}" cy="${y(row.sales)}" r="5"><title>${escapeHtml(row.label)}: ${escapeHtml(money(row.sales))} · ${row.billCount} bill${row.billCount === 1 ? "" : "s"}</title></circle>`).join("");
    svg.innerHTML = `${grid}${labels}<path class="chart-area" d="${area}"></path><path class="chart-line" d="${path}"></path>${circles}`;

    const peak = rows.reduce((best, row) => row.sales > best.sales ? row : best, rows[0]);
    footer.textContent = `Peak period: ${peak.label} with ${money(peak.sales)} from ${peak.billCount} paid bill${peak.billCount === 1 ? "" : "s"}.`;
}

function renderPieChart(categorySales) {
    const svg = $("categoryPieChart");
    const empty = $("pieChartEmpty");
    const legend = $("categoryLegend");
    const rows = (categorySales || []).map((row) => ({category: row.category || "Other", sales: Number(row.sales || 0)})).filter((row) => row.sales > 0);
    const total = rows.reduce((sum, row) => sum + row.sales, 0);
    if (!rows.length || total <= 0) {
        svg.innerHTML = "";
        legend.innerHTML = "";
        empty.classList.add("show");
        return;
    }
    empty.classList.remove("show");

    const colors = ["#e5ba55", "#75bd69", "#67a9ca", "#9882d8", "#e27a60", "#d6a24d"];
    const radius = 78;
    const circumference = 2 * Math.PI * radius;
    let offset = 0;
    const circles = rows.map((row, index) => {
        const length = row.sales / total * circumference;
        const circle = `<circle class="pie-slice" cx="120" cy="120" r="${radius}" stroke="${colors[index % colors.length]}" stroke-dasharray="${length} ${circumference - length}" stroke-dashoffset="${-offset}"><title>${escapeHtml(row.category)}: ${escapeHtml(money(row.sales))}</title></circle>`;
        offset += length;
        return circle;
    }).join("");
    svg.innerHTML = `${circles}<text class="pie-hole-label" x="120" y="116">${escapeHtml(compactMoney(total))}</text><text class="pie-hole-sub" x="120" y="134">TOTAL SALES</text>`;
    legend.innerHTML = rows.map((row, index) => `
        <div class="legend-row"><i class="legend-dot" style="background:${colors[index % colors.length]}"></i><span>${escapeHtml(row.category)}</span><strong>${percentage(row.sales, total)}%</strong></div>
    `).join("");
}

function renderTopItems(items) {
    const container = $("topItemsList");
    if (!items.length) {
        container.innerHTML = '<div class="empty-state">No menu item sales for this period.</div>';
        return;
    }
    const top = items.slice(0, 10);
    const maximum = Math.max(...top.map((item) => Number(item.quantitySold || 0)), 1);
    container.innerHTML = top.map((item, index) => {
        const quantity = Number(item.quantitySold || 0);
        return `
            <div class="screen-time-row">
                <span class="rank-number">${index + 1}</span>
                <div class="screen-time-info"><strong>${escapeHtml(item.itemName)}</strong><small>${escapeHtml(item.category || "Unassigned")} · ${quantity} sold</small></div>
                <span class="screen-time-value">${escapeHtml(money(item.totalSales))}</span>
                <div class="progress-track"><div class="progress-fill" style="width:${Math.max(3, quantity / maximum * 100)}%"></div></div>
            </div>`;
    }).join("");
}

async function loadPerformance(showLoading) {
    if (showLoading) {
        $("waiterPerformanceTable").innerHTML = '<tr><td colspan="5" class="empty-row">Loading waiter performance...</td></tr>';
        $("kitchenPerformanceTable").innerHTML = '<tr><td colspan="4" class="empty-row">Loading kitchen performance...</td></tr>';
    }
    const analytics = await apiFetch(buildAnalyticsUrl(state.performancePeriod, "performance"));
    state.performanceAnalytics = analytics;
    const query = `?from=${analytics.startDate}&to=${analytics.endDate}`;
    const [waiters, kitchen, staff] = await Promise.all([
        apiFetch(API.waiterPerformance + query),
        apiFetch(API.kitchenPerformance + query),
        apiFetch(API.staff)
    ]);
    state.waiterPerformance = waiters;
    state.kitchenPerformance = kitchen;
    state.staff = staff;
    $("performancePeriodLabel").textContent = analytics.label;
    $("kitchenPerformancePeriodLabel").textContent = analytics.label;
    renderPerformanceTables();
    renderPerformanceTab();
}

function renderPerformanceTables() {
    const staffByUsername = new Map(state.staff.map((staff) => [staff.username, staff]));
    $("waiterPerformanceTable").innerHTML = state.waiterPerformance.length
        ? state.waiterPerformance.map((row, index) => {
            const staff = staffByUsername.get(row.username);
            return `<tr><td>#${index + 1}</td><td><strong>${escapeHtml(row.waiterName)}</strong><br><small>${escapeHtml(row.username)}</small></td><td>${presencePill(staff)}</td><td><strong>${row.creditPoints}</strong></td><td><strong>${escapeHtml(money(row.totalPaidSales))}</strong></td></tr>`;
        }).join("")
        : '<tr><td colspan="5" class="empty-row">No waiter performance for this period.</td></tr>';

    $("kitchenPerformanceTable").innerHTML = state.kitchenPerformance.length
        ? state.kitchenPerformance.map((row, index) => {
            const staff = staffByUsername.get(row.username);
            return `<tr><td>#${index + 1}</td><td><strong>${escapeHtml(row.kitchenName)}</strong><br><small>${escapeHtml(row.username)}</small></td><td>${presencePill(staff)}</td><td><strong>${row.creditPoints}</strong></td></tr>`;
        }).join("")
        : '<tr><td colspan="4" class="empty-row">No kitchen performance for this period.</td></tr>';
}

function renderPerformanceTab() {
    document.querySelectorAll("[data-performance-tab]").forEach((button) => {
        button.classList.toggle("active", button.dataset.performanceTab === state.performanceTab);
    });
    $("waiterPerformancePane").classList.toggle("active", state.performanceTab === "waiter");
    $("kitchenPerformancePane").classList.toggle("active", state.performanceTab === "kitchen");

    const rows = state.performanceTab === "waiter" ? state.waiterPerformance : state.kitchenPerformance;
    const total = rows.reduce((sum, row) => sum + Number(row.creditPoints || 0), 0);
    const top = rows[0];
    const average = rows.length ? (total / rows.length).toFixed(1) : "0";
    if (state.performanceTab === "waiter") {
        $("performanceMetric1Label").textContent = "Waiters";
        $("performanceMetric2Label").textContent = "Orders Taken";
        $("performanceMetric3Label").textContent = "Top Waiter";
        $("performanceMetric4Label").textContent = "Average Orders";
        $("performanceMetric3").textContent = top?.waiterName || "--";
    } else {
        $("performanceMetric1Label").textContent = "Kitchen Staff";
        $("performanceMetric2Label").textContent = "Orders Completed";
        $("performanceMetric3Label").textContent = "Top Kitchen";
        $("performanceMetric4Label").textContent = "Average Completed";
        $("performanceMetric3").textContent = top?.kitchenName || "--";
    }
    $("performanceMetric1").textContent = rows.length;
    $("performanceMetric2").textContent = total;
    $("performanceMetric4").textContent = average;
}

async function loadMenuManagement(showLoading) {
    if (showLoading) $("managerMenuGrid").innerHTML = loadingState("Loading menu items...");
    const [categories, menuItems] = await Promise.all([apiFetch(API.categories), apiFetch(API.menuItems)]);
    state.categories = categories;
    state.menuItems = menuItems;
    renderCategoryOptions();
    renderMenuItems();
}

function renderCategoryOptions() {
    const filterValue = $("menuCategoryFilter").value || "ALL";
    $("menuCategoryFilter").innerHTML = '<option value="ALL">All categories</option>' + state.categories.map((category) => `<option value="${category.id}">${escapeHtml(category.name)}</option>`).join("");
    $("menuCategoryFilter").value = state.categories.some((category) => String(category.id) === filterValue) ? filterValue : "ALL";
    $("menuItemCategory").innerHTML = state.categories.map((category) => `<option value="${category.id}">${escapeHtml(category.name)}</option>`).join("");
}

function renderMenuItems() {
    const search = $("menuSearch").value.trim().toLowerCase();
    const category = $("menuCategoryFilter").value;
    const status = $("menuStatusFilter").value;
    const items = state.menuItems.filter((item) => {
        const matchesSearch = !search || `${item.name} ${item.description} ${item.categoryName}`.toLowerCase().includes(search);
        const matchesCategory = category === "ALL" || String(item.categoryId) === category;
        const matchesStatus = status === "ALL" || (status === "AVAILABLE" ? item.available : !item.available);
        return matchesSearch && matchesCategory && matchesStatus;
    });
    $("managerMenuGrid").innerHTML = items.length ? items.map((item) => `
        <article class="catalog-card">
            <img class="catalog-image" src="${escapeAttribute(item.imageUrl || "/menu-images/menu-placeholder.svg")}" alt="${escapeAttribute(item.name)}" onerror="this.src='/menu-images/menu-placeholder.svg'">
            <div class="catalog-body">
                <div class="catalog-top"><h3>${escapeHtml(item.name)}</h3>${item.available ? '<span class="status-pill available">Available</span>' : '<span class="status-pill inactive">Hidden</span>'}</div>
                <div class="catalog-price">${escapeHtml(money(item.price))}</div>
                <div class="prep-time-badge">⏱ ~${Number(item.preparationMinutes || 10)} min</div>
                <p class="catalog-description">${escapeHtml(item.description || "No description")}</p>
                <span class="status-pill reserved">${escapeHtml(item.categoryName || "Unassigned")}</span>
                <div class="catalog-actions">
                    <button type="button" data-menu-action="edit" data-menu-id="${item.id}">Edit</button>
                    ${item.available
                        ? `<button class="danger" type="button" data-menu-action="hide" data-menu-id="${item.id}">Hide</button>`
                        : `<button class="restore" type="button" data-menu-action="show" data-menu-id="${item.id}">Show</button>`}
                    <button class="delete" type="button" data-menu-action="delete" data-menu-id="${item.id}">Delete</button>
                </div>
            </div>
        </article>`).join("") : '<div class="empty-state">No menu items match the selected filters.</div>';
}

function openMenuDialog(item = null) {
    $("menuForm").reset();
    $("menuItemId").value = item?.id || "";
    $("menuDialogTitle").textContent = item ? "Edit Menu Item" : "Add Menu Item";
    $("menuItemName").value = item?.name || "";
    $("menuItemPrice").value = item?.price || "";
    $("menuItemPrepMinutes").value = item?.preparationMinutes || 10;
    $("menuItemDescription").value = item?.description || "";
    $("menuItemCategory").value = item?.categoryId || state.categories[0]?.id || "";
    $("menuItemAvailable").value = String(item?.available ?? true);
    $("menuItemImageUrl").value = item?.imageUrl || "";
    $("menuItemImageFile").value = "";
    $("menuImagePreview").src = item?.imageUrl || "/menu-images/menu-placeholder.svg";
    $("menuFormMessage").textContent = "";
    $("menuDialog").showModal();
}

async function saveMenuItem() {
    const id = $("menuItemId").value;
    $("menuFormMessage").textContent = "";
    $("saveMenuButton").disabled = true;
    try {
        let imageUrl = $("menuItemImageUrl").value.trim();
        const file = $("menuItemImageFile").files[0];
        if (file) {
            const formData = new FormData();
            formData.append("file", file);
            const uploaded = await apiFetch(API.menuImages, {method: "POST", body: formData});
            imageUrl = uploaded.imageUrl;
        }
        const body = {
            name: $("menuItemName").value.trim(),
            description: $("menuItemDescription").value.trim(),
            price: Number($("menuItemPrice").value),
            preparationMinutes: Number($("menuItemPrepMinutes").value),
            categoryId: Number($("menuItemCategory").value),
            imageUrl,
            available: $("menuItemAvailable").value === "true"
        };
        await apiFetch(id ? `${API.menuItems}/${id}` : API.menuItems, {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(body)
        });
        $("menuDialog").close();
        showToast(id ? "Menu item updated." : "Menu item added.", "success");
        await loadMenuManagement(false);
    } catch (error) {
        $("menuFormMessage").textContent = error.message;
    } finally {
        $("saveMenuButton").disabled = false;
    }
}

async function handleMenuAction(event) {
    const button = event.target.closest("[data-menu-action]");
    if (!button) return;
    const id = Number(button.dataset.menuId);
    const item = state.menuItems.find((entry) => Number(entry.id) === id);
    if (!item) return;

    const action = button.dataset.menuAction;
    if (action === "edit") {
        openMenuDialog(item);
        return;
    }

    if (action === "delete") {
        if (!window.confirm(`Permanently delete ${item.name}? This works only when the item has never been used in an order.`)) return;
        try {
            await apiFetch(`${API.menuItems}/${id}`, {method: "DELETE"});
            showToast("Menu item deleted permanently.", "success");
            await loadMenuManagement(false);
        } catch (error) {
            showToast(error.message, "error");
        }
        return;
    }

    const show = action === "show";
    if (!show && !window.confirm(`Hide ${item.name} from the waiter menu?`)) return;
    try {
        await apiFetch(`${API.menuItems}/${id}/availability`, {
            method: "PUT",
            body: JSON.stringify({available: show})
        });
        showToast(show ? "Menu item shown." : "Menu item hidden.", "success");
        await loadMenuManagement(false);
    } catch (error) {
        showToast(error.message, "error");
    }
}

function updateMenuPreview() {
    $("menuImagePreview").src = $("menuItemImageUrl").value.trim() || "/menu-images/menu-placeholder.svg";
}

function previewSelectedFile() {
    const file = $("menuItemImageFile").files[0];
    if (!file) return updateMenuPreview();
    const reader = new FileReader();
    reader.addEventListener("load", () => { $("menuImagePreview").src = reader.result; });
    reader.readAsDataURL(file);
}

async function loadTableManagement(showLoading) {
    if (showLoading) $("managerTablesTable").innerHTML = '<tr><td colspan="5" class="empty-row">Loading tables...</td></tr>';
    state.tables = await apiFetch(API.tables);
    renderTables();
}

function renderTables() {
    $("managerTablesTable").innerHTML = state.tables.length ? state.tables.map((table) => `
        <tr>
            <td><strong>${escapeHtml(table.tableNumber)}</strong></td>
            <td>${table.capacity ?? "--"}</td>
            <td>${statusPill(table.status)}</td>
            <td>${table.active ? '<span class="status-pill active">Active</span>' : '<span class="status-pill inactive">Disabled</span>'}</td>
            <td><div class="table-actions">
                <button class="edit" type="button" data-table-action="edit" data-table-id="${table.id}">Edit</button>
                ${table.active
                    ? `<button class="disable" type="button" data-table-action="disable" data-table-id="${table.id}">Disable</button>`
                    : `<button class="restore" type="button" data-table-action="restore" data-table-id="${table.id}">Restore</button>`}
            </div></td>
        </tr>`).join("") : '<tr><td colspan="5" class="empty-row">No restaurant tables found.</td></tr>';
}

function openTableDialog(table = null) {
    $("tableForm").reset();
    $("tableId").value = table?.id || "";
    $("tableDialogTitle").textContent = table ? "Edit Table" : "Add Table";
    $("tableNumber").value = table?.tableNumber || "";
    $("tableCapacity").value = table?.capacity || 4;
    $("tableActive").value = String(table?.active ?? true);
    $("tableFormMessage").textContent = "";
    $("tableDialog").showModal();
}

async function saveTable() {
    const id = $("tableId").value;
    $("tableFormMessage").textContent = "";
    $("saveTableButton").disabled = true;
    try {
        const body = {
            tableNumber: $("tableNumber").value.trim(),
            capacity: Number($("tableCapacity").value),
            active: $("tableActive").value === "true"
        };
        await apiFetch(id ? `${API.tables}/${id}` : API.tables, {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(body)
        });
        $("tableDialog").close();
        showToast(id ? "Table updated." : "Table added.", "success");
        await loadTableManagement(false);
    } catch (error) {
        $("tableFormMessage").textContent = error.message;
    } finally {
        $("saveTableButton").disabled = false;
    }
}

async function handleTableAction(event) {
    const button = event.target.closest("[data-table-action]");
    if (!button) return;
    const id = Number(button.dataset.tableId);
    const table = state.tables.find((entry) => Number(entry.id) === id);
    if (!table) return;
    if (button.dataset.tableAction === "edit") {
        openTableDialog(table);
        return;
    }
    const restore = button.dataset.tableAction === "restore";
    if (!restore && !window.confirm(`Disable ${table.tableNumber}? It will disappear from waiter and cashier.`)) return;
    await apiFetch(`${API.tables}/${id}/active`, {
        method: "PUT",
        body: JSON.stringify({active: restore})
    });
    showToast(restore ? "Table restored." : "Table disabled.", "success");
    await loadTableManagement(false);
}

async function loadPayments(showLoading) {
    if (showLoading) $("paymentsTable").innerHTML = '<tr><td colspan="8" class="empty-row">Loading payment history...</td></tr>';
    const from = $("paymentFrom").value;
    const to = $("paymentTo").value;
    const rows = await apiFetch(`${API.payments}?from=${from}&to=${to}`);
    renderPaymentRows($("paymentsTable"), rows, 8);
}

function renderPaymentRows(container, rows, colspan) {
    if (!rows.length) {
        container.innerHTML = `<tr><td colspan="${colspan}" class="empty-row">No payments found for this period.</td></tr>`;
        return;
    }
    const compact = colspan === 6;
    container.innerHTML = rows.map((payment) => compact
        ? `<tr><td>${escapeHtml(payment.batchReference || `PAY-${payment.paymentId}`)}</td><td>${escapeHtml(payment.tableNumber)}</td><td>${escapeHtml(payment.cashierName)}</td><td>${escapeHtml(payment.paymentMethod)}</td><td><strong>${escapeHtml(money(payment.amount))}</strong></td><td>${escapeHtml(dateTime(payment.paidAt))}</td></tr>`
        : `<tr><td>${escapeHtml(payment.batchReference || `PAY-${payment.paymentId}`)}</td><td>#${payment.orderId}</td><td>${escapeHtml(payment.tableNumber)}</td><td>${escapeHtml(payment.cashierName)}</td><td>${escapeHtml(payment.waiterName)}</td><td>${escapeHtml(payment.paymentMethod)}</td><td><strong>${escapeHtml(money(payment.amount))}</strong></td><td>${escapeHtml(dateTime(payment.paidAt))}</td></tr>`
    ).join("");
}

async function loadStaffManagement(showLoading) {
    if (showLoading) $("staffTable").innerHTML = '<tr><td colspan="7" class="empty-row">Loading staff...</td></tr>';
    state.staff = await apiFetch(API.staff);
    $("staffTable").innerHTML = state.staff.length ? state.staff.map((staff) => {
        const manageable = ["WAITER", "CASHIER", "KITCHEN"].includes(staff.role);
        const actions = manageable ? `<div class="table-actions staff-actions">
            <button class="edit" type="button" data-staff-action="edit" data-staff-id="${staff.id}">Edit</button>
            ${staff.active
                ? `<button class="disable" type="button" data-staff-action="disable" data-staff-id="${staff.id}">Disable</button>`
                : `<button class="restore" type="button" data-staff-action="enable" data-staff-id="${staff.id}">Enable</button>`}
            <button class="delete" type="button" data-staff-action="delete" data-staff-id="${staff.id}">Delete</button>
        </div>` : '<span class="protected-note">Protected</span>';
        return `<tr><td><strong>${escapeHtml(staff.fullName)}</strong></td><td>${escapeHtml(staff.username)}</td><td>${escapeHtml(staff.role)}</td><td>${staff.active ? '<span class="status-pill active">Active</span>' : '<span class="status-pill inactive">Disabled</span>'}</td><td>${staff.online ? '<span class="status-pill online">Online</span>' : '<span class="status-pill offline">Offline</span>'}</td><td>${escapeHtml(staff.lastSeenAt ? dateTime(staff.lastSeenAt) : "Never")}</td><td>${actions}</td></tr>`;
    }).join("") : '<tr><td colspan="7" class="empty-row">No staff accounts found.</td></tr>';
}

function openStaffDialog(staff = null) {
    $("staffForm").reset();
    $("staffId").value = staff?.id || "";
    $("staffDialogTitle").textContent = staff ? "Edit Staff" : "Add Staff";
    $("staffFullName").value = staff?.fullName || "";
    $("staffUsername").value = staff?.username || "";
    $("staffRole").value = staff?.role || "WAITER";
    $("staffPassword").value = "";
    $("staffConfirmPassword").value = "";
    $("staffPassword").required = !staff;
    $("staffConfirmPassword").required = !staff;
    $("staffPasswordLabel").childNodes[0].nodeValue = staff ? "New Password (optional)" : "Initial Password";
    $("staffConfirmPasswordLabel").childNodes[0].nodeValue = staff ? "Confirm New Password" : "Confirm Password";
    $("staffFormHint").textContent = staff
        ? "Leave the password blank to keep the current password. Managers can edit only Waiter, Cashier and Kitchen accounts in this restaurant."
        : "Manager accounts can create only Waiter, Cashier and Kitchen staff for their assigned restaurant.";
    $("saveStaffButton").textContent = staff ? "Save Changes" : "Create Staff";
    $("staffFormMessage").textContent = "";
    $("saveStaffButton").disabled = false;
    $("staffDialog").showModal();
    window.setTimeout(() => $("staffFullName").focus(), 0);
}

async function saveStaff() {
    const form = $("staffForm");
    const message = $("staffFormMessage");
    const id = $("staffId").value;
    message.textContent = "";

    if (!form.reportValidity()) return;
    if ($("staffPassword").value !== $("staffConfirmPassword").value) {
        message.textContent = "Passwords do not match.";
        $("staffConfirmPassword").focus();
        return;
    }

    const payload = {
        fullName: $("staffFullName").value.trim(),
        username: $("staffUsername").value.trim(),
        role: $("staffRole").value,
        password: $("staffPassword").value
    };

    $("saveStaffButton").disabled = true;
    message.textContent = id ? "Saving staff changes..." : "Creating staff account...";
    try {
        const saved = await apiFetch(id ? `${API.staff}/${id}` : API.staff, {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(payload)
        });
        $("staffDialog").close();
        showToast(id ? `${saved.fullName} account updated.` : `${saved.fullName} (${saved.role}) account created.`, "success");
        await loadStaffManagement(false);
    } catch (error) {
        message.textContent = error.message;
    } finally {
        $("saveStaffButton").disabled = false;
    }
}

async function handleStaffAction(event) {
    const button = event.target.closest("[data-staff-action]");
    if (!button) return;
    const id = Number(button.dataset.staffId);
    const staff = state.staff.find((row) => Number(row.id) === id);
    if (!staff) return;
    const action = button.dataset.staffAction;

    if (action === "edit") {
        openStaffDialog(staff);
        return;
    }

    if (action === "delete") {
        if (!window.confirm(`Permanently delete ${staff.fullName}? Staff with order, payment, kitchen or reservation history cannot be deleted.`)) return;
        try {
            await apiFetch(`${API.staff}/${id}`, {method: "DELETE"});
            showToast("Staff account deleted permanently.", "success");
            await loadStaffManagement(false);
        } catch (error) {
            showToast(error.message, "error");
        }
        return;
    }

    const active = action === "enable";
    if (!active && !window.confirm(`Disable ${staff.fullName}? They will not be able to log in until enabled again.`)) return;
    try {
        await apiFetch(`${API.staff}/${id}/active`, {
            method: "PUT",
            body: JSON.stringify({active})
        });
        showToast(active ? "Staff account enabled." : "Staff account disabled.", "success");
        await loadStaffManagement(false);
    } catch (error) {
        showToast(error.message, "error");
    }
}

function buildAnalyticsUrl(period, prefix) {
    const params = new URLSearchParams({period});
    if (period === "DAY" || period === "WEEK") {
        params.set("date", $(`${prefix}Date`).value || localDateValue(new Date()));
    }
    if (period === "MONTH") {
        params.set("month", $(`${prefix}Month`).value || localDateValue(new Date()).slice(0, 7));
    }
    return `${API.analytics}?${params.toString()}`;
}

function setActivePeriodButtons(group, period) {
    document.querySelectorAll(`[data-period-group="${group}"] button`).forEach((button) => {
        button.classList.toggle("active", button.dataset.period === period);
    });
}

function updateConditionalInputs(prefix, period) {
    $(`${prefix}DateWrap`).classList.toggle("show", period === "DAY" || period === "WEEK");
    $(`${prefix}MonthWrap`).classList.toggle("show", period === "MONTH");
}

function readStoredUser() {
    try {
        return JSON.parse(sessionStorage.getItem("restaurantUser") || "null") || {fullName: "Manager", username: "manager", role: "MANAGER"};
    } catch (error) {
        return {fullName: "Manager", username: "manager", role: "MANAGER"};
    }
}

async function loadProfile() {
    try {
        const profile = await apiFetch(API.profile);
        sessionStorage.setItem("restaurantUser", JSON.stringify(profile));
        renderProfile(profile);
    } catch (error) {
        console.warn("Could not load manager profile.", error);
    }
}

async function sendHeartbeat() {
    try {
        const profile = await apiFetch(API.heartbeat, {method: "POST"});
        renderProfile(profile);
        setConnection(true);
    } catch (error) {
        setConnection(false);
    }
}

function renderProfile(profile) {
    const name = profile.fullName || profile.username || "Manager";
    $("profileName").textContent = name;
    $("profileUsername").textContent = profile.username || "manager";
    $("profileRole").textContent = profile.role || "MANAGER";
    $("profileAccount").textContent = profile.active === false ? "DISABLED" : "ACTIVE";
    $("profilePresence").textContent = profile.online === false ? "OFFLINE" : "ONLINE";
    $("profileAvatar").textContent = name.trim().charAt(0).toUpperCase() || "M";
}

async function logout() {
    try {
        await fetch(API.logout, {method: "POST", credentials: "include"});
    } finally {
        sessionStorage.removeItem("restaurantUser");
        window.location.href = "/";
    }
}

async function apiFetch(url, options = {}) {
    const isFormData = options.body instanceof FormData;
    const response = await fetch(url, {
        credentials: "include",
        ...options,
        headers: {
            ...(!isFormData && options.body ? {"Content-Type": "application/json"} : {}),
            ...(options.headers || {})
        }
    });

    let body = null;
    const contentType = response.headers.get("content-type") || "";
    if (contentType.includes("application/json")) {
        body = await response.json();
    } else {
        const text = await response.text();
        body = text ? {message: text} : null;
    }

    if (response.status === 401) throw new Error("Your login session has expired.");
    if (response.status === 403) throw new Error("Your account cannot access this function.");
    if (!response.ok) throw new Error(body?.detail || body?.message || `Request failed with status ${response.status}.`);
    return body;
}

function setConnection(online) {
    [$("connectionDot"), $("sidebarConnectionDot")].forEach((dot) => {
        dot.classList.toggle("online", online);
        dot.classList.toggle("offline", !online);
    });
    $("connectionText").textContent = online ? "Connected" : "Disconnected";
    $("sidebarConnectionText").textContent = online ? "Connected" : "Disconnected";
}

function openSidebar() {
    $("managerSidebar").classList.add("open");
    $("sidebarBackdrop").classList.add("show");
}

function closeSidebar() {
    $("managerSidebar").classList.remove("open");
    $("sidebarBackdrop").classList.remove("show");
}

function showToast(message, type = "") {
    window.clearTimeout(toastTimer);
    $("managerToast").textContent = message;
    $("managerToast").className = `toast show ${type}`.trim();
    toastTimer = window.setTimeout(() => { $("managerToast").className = "toast"; }, 3500);
}

function fulfilledValue(result, fallback) {
    return result.status === "fulfilled" ? result.value : fallback;
}

function loadingState(message) {
    return `<div class="empty-state">${escapeHtml(message)}</div>`;
}

function presencePill(staff) {
    if (!staff) return '<span class="status-pill offline">Unknown</span>';
    return staff.online ? '<span class="status-pill online">Online</span>' : '<span class="status-pill offline">Offline</span>';
}

function statusPill(status) {
    const normalized = String(status || "AVAILABLE").toLowerCase();
    return `<span class="status-pill ${escapeAttribute(normalized)}">${escapeHtml(status || "AVAILABLE")}</span>`;
}

function money(value) {
    return `${Number(value || 0).toLocaleString("en-US", {maximumFractionDigits: 2})} MMK`;
}

function compactMoney(value) {
    return Number(value || 0).toLocaleString("en-US", {notation: "compact", maximumFractionDigits: 1});
}

function percentage(value, total) {
    return total ? (Number(value) / Number(total) * 100).toFixed(1) : "0.0";
}

function dateTime(value) {
    if (!value) return "--";
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? String(value) : new Intl.DateTimeFormat("en-US", {
        year: "numeric", month: "short", day: "numeric", hour: "numeric", minute: "2-digit"
    }).format(date);
}

function localDateValue(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function escapeAttribute(value) {
    return escapeHtml(value).replaceAll("`", "&#096;");
}
