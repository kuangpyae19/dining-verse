const OWNER_API = {
    profile: "/api/auth/me",
    heartbeat: "/api/auth/heartbeat",
    logout: "/api/auth/logout",
    restaurants: "/api/owner/restaurants",
    overview: (period) => `/api/owner/overview?period=${encodeURIComponent(period)}`,
    restaurantSales: (id, period) => `/api/owner/restaurants/${id}/sales?period=${encodeURIComponent(period)}`,
    restaurant: (id) => `/api/owner/restaurants/${id}`,
    restaurantActive: (id) => `/api/owner/restaurants/${id}/active`
};

const ownerState = {
    view: "overview",
    overviewPeriod: "TODAY",
    reportPeriod: "TODAY",
    restaurants: [],
    selectedRestaurantId: null
};

const ownerViewMeta = {
    overview: ["GROUP PERFORMANCE", "Executive Overview"],
    restaurants: ["MULTI-BRANCH CONTROL", "Restaurants"],
    reports: ["BRANCH SALES", "Sales Reports"]
};

const owner$ = (id) => document.getElementById(id);
let ownerToastTimer = null;

document.addEventListener("DOMContentLoaded", initializeOwner);

async function initializeOwner() {
    bindOwnerEvents();
    await loadOwnerProfile();
    await loadRestaurants();
    await loadOwnerOverview();
    await loadSelectedRestaurantReport();
    window.setInterval(sendOwnerHeartbeat, 60000);
}

async function ownerFetch(url, options = {}) {
    const response = await fetch(url, {
        credentials: "include",
        ...options,
        headers: {
            ...(options.body ? {"Content-Type": "application/json"} : {}),
            ...(options.headers || {})
        }
    });
    if (response.status === 401) {
        window.location.href = "/";
        throw new Error("Your session has expired.");
    }
    if (response.status === 403) throw new Error("This account cannot access owner functions.");
    if (!response.ok) {
        let message = `Request failed with status ${response.status}.`;
        try {
            const body = await response.json();
            message = body.message || body.detail || message;
        } catch (_) {}
        throw new Error(message);
    }
    if (response.status === 204) return null;
    return response.json();
}

async function loadOwnerProfile() {
    try {
        const profile = await ownerFetch(OWNER_API.profile);
        const name = profile.fullName || profile.username || "Owner";
        owner$("ownerProfileName").textContent = name;
        owner$("ownerProfileUsername").textContent = profile.username || "owner";
        owner$("ownerProfileRole").textContent = profile.role || "OWNER";
        owner$("ownerAvatar").textContent = name.trim().charAt(0).toUpperCase() || "O";
        sessionStorage.setItem("restaurantUser", JSON.stringify(profile));
        setOwnerConnection(true);
    } catch (error) {
        setOwnerConnection(false);
        showOwnerToast(error.message, "error");
    }
}

async function sendOwnerHeartbeat() {
    try {
        await ownerFetch(OWNER_API.heartbeat, {method: "POST"});
        setOwnerConnection(true);
    } catch (_) {
        setOwnerConnection(false);
    }
}

async function loadRestaurants() {
    try {
        ownerState.restaurants = await ownerFetch(OWNER_API.restaurants);
        if (!ownerState.selectedRestaurantId && ownerState.restaurants.length) {
            const firstActive = ownerState.restaurants.find((row) => row.active) || ownerState.restaurants[0];
            ownerState.selectedRestaurantId = firstActive.id;
        }
        renderRestaurants();
        renderRestaurantSelect();
        setOwnerConnection(true);
    } catch (error) {
        owner$("restaurantGrid").innerHTML = `<div class="owner-empty">${escapeOwnerHtml(error.message)}</div>`;
        setOwnerConnection(false);
    }
}

async function loadOwnerOverview() {
    try {
        const data = await ownerFetch(OWNER_API.overview(ownerState.overviewPeriod));
        owner$("ownerTotalSales").textContent = ownerMoney(data.totalSales);
        owner$("ownerRestaurantCount").textContent = String(data.restaurantCount || 0);
        owner$("ownerPaidOrders").textContent = String(data.paidOrders || 0);
        owner$("ownerAverageWait").textContent = `${Number(data.averageCustomerWaitMinutes || 0).toFixed(1)} min`;
        owner$("ownerLateOrders").textContent = String(data.lateOrders || 0);
        renderComparison(data.restaurants || []);
        setOwnerConnection(true);
    } catch (error) {
        owner$("ownerComparisonTable").innerHTML = `<tr><td colspan="6">${escapeOwnerHtml(error.message)}</td></tr>`;
        setOwnerConnection(false);
    }
}

async function loadSelectedRestaurantReport() {
    if (!ownerState.selectedRestaurantId) {
        owner$("ownerTrend").innerHTML = '<div class="owner-empty">No restaurant is available.</div>';
        return;
    }
    try {
        const data = await ownerFetch(OWNER_API.restaurantSales(ownerState.selectedRestaurantId, ownerState.reportPeriod));
        owner$("reportSales").textContent = ownerMoney(data.totalSales);
        owner$("reportBills").textContent = String(data.paidBills || 0);
        owner$("reportOrders").textContent = String(data.paidOrders || 0);
        owner$("reportAverageBill").textContent = ownerMoney(data.averageBill);
        owner$("reportAverageWait").textContent = `${Number(data.averageCustomerWaitMinutes || 0).toFixed(1)} min`;
        owner$("reportLateOrders").textContent = String(data.lateOrders || 0);
        owner$("reportTitle").textContent = `${data.restaurantName || "Restaurant"} Sales`;
        owner$("reportPeriodLabel").textContent = data.periodLabel || ownerState.reportPeriod;
        renderTrend(data.trend || []);
        setOwnerConnection(true);
    } catch (error) {
        owner$("ownerTrend").innerHTML = `<div class="owner-empty">${escapeOwnerHtml(error.message)}</div>`;
        setOwnerConnection(false);
    }
}

function renderComparison(rows) {
    owner$("ownerComparisonTable").innerHTML = rows.length
        ? rows.map((row) => `
            <tr>
                <td><strong>${escapeOwnerHtml(row.restaurantName || "Restaurant")}</strong><br><small>${escapeOwnerHtml(row.branchCode || "")}</small></td>
                <td>${ownerMoney(row.totalSales)}</td>
                <td>${Number(row.paidOrders || 0)}</td>
                <td>${ownerMoney(row.averageBill)}</td>
                <td>${Number(row.averageCustomerWaitMinutes || 0).toFixed(1)} min</td>
                <td>${Number(row.lateOrders || 0)}</td>
            </tr>`).join("")
        : '<tr><td colspan="6">No restaurant sales were found for this period.</td></tr>';
}

function renderRestaurants() {
    owner$("restaurantGrid").innerHTML = ownerState.restaurants.length
        ? ownerState.restaurants.map((restaurant) => `
            <article class="restaurant-card">
                <div class="restaurant-card-head">
                    <div><h3>${escapeOwnerHtml(restaurant.name)}</h3><span class="branch-code">${escapeOwnerHtml(restaurant.branchCode)}</span></div>
                    <span class="branch-status ${restaurant.active ? "active" : "inactive"}">${restaurant.active ? "Active" : "Disabled"}</span>
                </div>
                <div class="restaurant-details">
                    <span><b>Address:</b> ${escapeOwnerHtml(restaurant.address || "Not set")}</span>
                    <span><b>Phone:</b> ${escapeOwnerHtml(restaurant.phone || "Not set")}</span>
                    <span><b>Manager:</b> ${escapeOwnerHtml(restaurant.managerName || "Unassigned")}</span>
                    <span><b>Staff:</b> ${Number(restaurant.staffCount || 0)}</span>
                </div>
                <div class="restaurant-actions">
                    <button type="button" data-restaurant-report="${restaurant.id}">View Sales</button>
                    <button type="button" data-restaurant-edit="${restaurant.id}">Edit</button>
                    <button type="button" data-restaurant-active="${restaurant.id}" data-next-active="${!restaurant.active}">${restaurant.active ? "Disable" : "Enable"}</button>
                </div>
            </article>`).join("")
        : '<div class="owner-empty">No restaurants have been created yet.</div>';
}

function renderRestaurantSelect() {
    const select = owner$("reportRestaurantSelect");
    select.innerHTML = ownerState.restaurants.map((restaurant) =>
        `<option value="${restaurant.id}">${escapeOwnerHtml(restaurant.name)} (${escapeOwnerHtml(restaurant.branchCode)})</option>`
    ).join("");
    if (ownerState.selectedRestaurantId) select.value = String(ownerState.selectedRestaurantId);
}

function renderTrend(points) {
    if (!points.length) {
        owner$("ownerTrend").innerHTML = '<div class="owner-empty">No sales data for this period.</div>';
        return;
    }
    const maximum = Math.max(0, ...points.map((point) => Number(point.sales || 0)));
    owner$("ownerTrend").innerHTML = points.map((point) => {
        const sales = Number(point.sales || 0);
        const height = maximum <= 0 ? 2 : Math.max(2, Math.round((sales / maximum) * 180));
        return `
            <div class="trend-column" title="${escapeOwnerAttribute(point.label)} · ${escapeOwnerAttribute(ownerMoney(sales))} · ${Number(point.billCount || 0)} bills">
                <span class="trend-value">${shortMoney(sales)}</span>
                <div class="trend-bar-wrap"><div class="trend-bar" style="height:${height}px"></div></div>
                <span class="trend-label">${escapeOwnerHtml(point.label)}</span>
            </div>`;
    }).join("");
}

function openRestaurantDialog(restaurant = null) {
    owner$("restaurantForm").reset();
    owner$("restaurantId").value = restaurant?.id || "";
    owner$("restaurantDialogEyebrow").textContent = restaurant ? "RESTAURANT DETAILS" : "NEW BRANCH";
    owner$("restaurantDialogTitle").textContent = restaurant ? "Edit Restaurant" : "Add Restaurant";
    owner$("restaurantName").value = restaurant?.name || "";
    owner$("restaurantBranchCode").value = restaurant?.branchCode || "";
    owner$("restaurantAddress").value = restaurant?.address || "";
    owner$("restaurantPhone").value = restaurant?.phone || "";
    owner$("restaurantManagerBox").hidden = Boolean(restaurant);
    owner$("restaurantFormMessage").textContent = "";
    owner$("saveRestaurantButton").textContent = restaurant ? "Save Changes" : "Create Restaurant";
    owner$("restaurantDialog").showModal();
}

async function saveRestaurant(event) {
    event.preventDefault();
    const id = owner$("restaurantId").value;
    const username = owner$("restaurantManagerUsername").value.trim();
    const fullName = owner$("restaurantManagerName").value.trim();
    const password = owner$("restaurantManagerPassword").value;
    if (!id && (username || fullName || password) && !(username && fullName && password)) {
        owner$("restaurantFormMessage").textContent = "Complete all manager fields, or leave all three empty.";
        return;
    }

    const button = owner$("saveRestaurantButton");
    button.disabled = true;
    owner$("restaurantFormMessage").textContent = "";
    const base = {
        name: owner$("restaurantName").value.trim(),
        branchCode: owner$("restaurantBranchCode").value.trim(),
        address: owner$("restaurantAddress").value.trim(),
        phone: owner$("restaurantPhone").value.trim()
    };
    const payload = id ? base : {
        ...base,
        managerFullName: fullName || null,
        managerUsername: username || null,
        managerPassword: password || null
    };

    try {
        await ownerFetch(id ? OWNER_API.restaurant(id) : OWNER_API.restaurants, {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(payload)
        });
        owner$("restaurantDialog").close();
        owner$("restaurantForm").reset();
        showOwnerToast(id ? "Restaurant details updated." : "Restaurant created with 12 default tables.", "success");
        await loadRestaurants();
        await loadOwnerOverview();
        await loadSelectedRestaurantReport();
    } catch (error) {
        owner$("restaurantFormMessage").textContent = error.message;
    } finally {
        button.disabled = false;
    }
}

async function setRestaurantActive(id, active) {
    try {
        await ownerFetch(OWNER_API.restaurantActive(id), {method: "PUT", body: JSON.stringify({active})});
        showOwnerToast(active ? "Restaurant enabled." : "Restaurant disabled. Historical sales are preserved.", "success");
        await loadRestaurants();
        await loadOwnerOverview();
    } catch (error) {
        showOwnerToast(error.message, "error");
    }
}

function switchOwnerView(view) {
    ownerState.view = view;
    document.querySelectorAll(".owner-workspace").forEach((section) => section.classList.remove("active"));
    owner$(`owner-view-${view}`).classList.add("active");
    document.querySelectorAll(".owner-nav-item").forEach((button) => button.classList.toggle("active", button.dataset.view === view));
    const meta = ownerViewMeta[view] || ownerViewMeta.overview;
    owner$("ownerViewEyebrow").textContent = meta[0];
    owner$("ownerViewTitle").textContent = meta[1];
    closeOwnerSidebar();
    if (view === "reports") loadSelectedRestaurantReport();
}

function bindOwnerEvents() {
    document.querySelectorAll(".owner-nav-item").forEach((button) => button.addEventListener("click", () => switchOwnerView(button.dataset.view)));
    document.querySelectorAll("[data-goto]").forEach((button) => button.addEventListener("click", () => switchOwnerView(button.dataset.goto)));

    document.querySelectorAll("[data-period-group='overview'] button").forEach((button) => button.addEventListener("click", async () => {
        ownerState.overviewPeriod = button.dataset.period;
        setActivePeriod("overview", ownerState.overviewPeriod);
        await loadOwnerOverview();
    }));
    document.querySelectorAll("[data-period-group='report'] button").forEach((button) => button.addEventListener("click", async () => {
        ownerState.reportPeriod = button.dataset.period;
        setActivePeriod("report", ownerState.reportPeriod);
        await loadSelectedRestaurantReport();
    }));

    owner$("reportRestaurantSelect").addEventListener("change", async (event) => {
        ownerState.selectedRestaurantId = Number(event.target.value);
        await loadSelectedRestaurantReport();
    });
    owner$("addRestaurantButton").addEventListener("click", () => openRestaurantDialog());
    owner$("restaurantForm").addEventListener("submit", saveRestaurant);
    owner$("closeRestaurantDialog").addEventListener("click", () => owner$("restaurantDialog").close());
    owner$("cancelRestaurantButton").addEventListener("click", () => owner$("restaurantDialog").close());

    owner$("restaurantGrid").addEventListener("click", async (event) => {
        const reportButton = event.target.closest("[data-restaurant-report]");
        if (reportButton) {
            ownerState.selectedRestaurantId = Number(reportButton.dataset.restaurantReport);
            renderRestaurantSelect();
            switchOwnerView("reports");
            await loadSelectedRestaurantReport();
            return;
        }
        const editButton = event.target.closest("[data-restaurant-edit]");
        if (editButton) {
            const restaurant = ownerState.restaurants.find((row) => Number(row.id) === Number(editButton.dataset.restaurantEdit));
            if (restaurant) openRestaurantDialog(restaurant);
            return;
        }
        const activeButton = event.target.closest("[data-restaurant-active]");
        if (activeButton) {
            const id = Number(activeButton.dataset.restaurantActive);
            const active = activeButton.dataset.nextActive === "true";
            if (!active && !window.confirm("Disable this restaurant? Historical sales will remain available.")) return;
            await setRestaurantActive(id, active);
        }
    });

    owner$("ownerRefreshButton").addEventListener("click", async () => {
        await Promise.allSettled([loadRestaurants(), loadOwnerOverview(), loadSelectedRestaurantReport()]);
        showOwnerToast("Owner dashboard refreshed.", "success");
    });
    owner$("ownerProfileButton").addEventListener("click", () => owner$("ownerProfileMenu").classList.toggle("show"));
    owner$("ownerLogoutButton").addEventListener("click", logoutOwner);
    owner$("ownerMobileMenu").addEventListener("click", openOwnerSidebar);
    owner$("ownerSidebarBackdrop").addEventListener("click", closeOwnerSidebar);
    document.addEventListener("click", (event) => {
        if (!event.target.closest(".owner-profile-wrap")) owner$("ownerProfileMenu").classList.remove("show");
    });
}

function setActivePeriod(group, period) {
    document.querySelectorAll(`[data-period-group='${group}'] button`).forEach((button) => button.classList.toggle("active", button.dataset.period === period));
}

function setOwnerConnection(online) {
    owner$("ownerConnectionText").textContent = online ? "Connected" : "Disconnected";
    owner$("sidebarStatusText").textContent = online ? "System Online" : "Connection Lost";
    owner$("ownerConnectionDot").className = online ? "online" : "offline";
    owner$("sidebarStatusDot").className = `owner-status-dot ${online ? "online" : "offline"}`;
}

function openOwnerSidebar() { owner$("ownerSidebar").classList.add("open"); owner$("ownerSidebarBackdrop").classList.add("show"); }
function closeOwnerSidebar() { owner$("ownerSidebar").classList.remove("open"); owner$("ownerSidebarBackdrop").classList.remove("show"); }

async function logoutOwner() {
    try { await fetch(OWNER_API.logout, {method: "POST", credentials: "include"}); } catch (_) {}
    sessionStorage.removeItem("restaurantUser");
    window.location.href = "/";
}

function ownerMoney(value) {
    const number = Number(value || 0);
    return `${new Intl.NumberFormat("en-US", {maximumFractionDigits: 0}).format(number)} MMK`;
}
function shortMoney(value) {
    const number = Number(value || 0);
    if (number >= 1_000_000) return `${(number / 1_000_000).toFixed(1)}M`;
    if (number >= 1_000) return `${(number / 1_000).toFixed(0)}K`;
    return String(Math.round(number));
}
function escapeOwnerHtml(value) { return String(value ?? "").replace(/[&<>"']/g, (char) => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#039;"}[char])); }
function escapeOwnerAttribute(value) { return escapeOwnerHtml(value).replace(/`/g, "&#096;"); }
function showOwnerToast(message, type = "") {
    window.clearTimeout(ownerToastTimer);
    const toast = owner$("ownerToast");
    toast.textContent = message;
    toast.className = `owner-toast show ${type}`.trim();
    ownerToastTimer = window.setTimeout(() => { toast.className = "owner-toast"; }, 3500);
}
