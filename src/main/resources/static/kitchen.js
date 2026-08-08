const API = {
    orders: "/api/kitchen/orders",
    updateStatus: (orderId) =>
        `/api/kitchen/orders/${orderId}/status`,
    profile: "/api/auth/me",
    heartbeat: "/api/auth/heartbeat",
    logout: "/api/auth/logout"
};

const state = {
    orders: [],
    selectedStatus: "ALL",
    searchText: "",
    refreshInProgress: false
};

const elements = {
    ordersContainer: document.getElementById("ordersContainer"),

    activeOrderCount: document.getElementById("activeOrderCount"),
    newOrderCount: document.getElementById("newOrderCount"),
    preparingOrderCount: document.getElementById("preparingOrderCount"),

    refreshButton: document.getElementById("refreshButton"),

    searchInput: document.getElementById("searchInput"),
    statusTabs: document.querySelectorAll(".status-tab"),

    profileButton: document.getElementById("profileButton"),
    profileMenu: document.getElementById("profileMenu"),
    profileAvatar: document.getElementById("profileAvatar"),
    profileName: document.getElementById("profileName"),
    profileUsername: document.getElementById("profileUsername"),
    profileRole: document.getElementById("profileRole"),
    profileAccountStatus: document.getElementById("profileAccountStatus"),
    profilePresenceStatus: document.getElementById("profilePresenceStatus"),
    logoutButton: document.getElementById("logoutButton"),

    connectionDot: document.getElementById("connectionDot"),
    connectionText: document.getElementById("connectionText"),

    toastMessage: document.getElementById("toastMessage")
};

let toastTimer = null;

function readLoggedInUser() {
    try {
        const savedUser =
            sessionStorage.getItem("restaurantUser");

        if (!savedUser) {
            return {
                fullName: "Kitchen Staff",
                username: "kitchen",
                role: "KITCHEN"
            };
        }

        return JSON.parse(savedUser);
    } catch (error) {
        console.warn(
            "Could not read saved kitchen user.",
            error
        );

        return {
            fullName: "Kitchen Staff",
            username: "kitchen",
            role: "KITCHEN"
        };
    }
}

function renderProfile(user = readLoggedInUser()) {
    const displayName = user.fullName || user.username || "Kitchen Staff";
    elements.profileName.textContent = displayName;
    elements.profileUsername.textContent = user.username || "kitchen";
    elements.profileRole.textContent = String(user.role || "KITCHEN").replaceAll("_", " ");
    elements.profileAvatar.textContent = displayName.trim().charAt(0).toUpperCase() || "K";
    elements.profileAccountStatus.textContent = user.active === false ? "DISABLED" : "ACTIVE";
    elements.profilePresenceStatus.textContent = user.online === false ? "OFFLINE" : "ONLINE";
}

async function loadProfile() {
    try {
        const profile = await apiFetch(API.profile);
        sessionStorage.setItem("restaurantUser", JSON.stringify(profile));
        renderProfile(profile);
    } catch (error) {
        console.warn("Could not load kitchen profile.", error);
    }
}

async function sendHeartbeat() {
    try {
        const profile = await apiFetch(API.heartbeat, { method: "POST" });
        renderProfile(profile);
    } catch (error) {
        setConnectionStatus("offline", "Disconnected");
    }
}

function normalizeStatus(status) {
    return String(status || "NEW")
        .trim()
        .toUpperCase();
}

function setConnectionStatus(status, message) {
    elements.connectionDot.className =
        `connection-dot ${status}`;

    elements.connectionText.textContent = message;
}

async function apiFetch(url, options = {}) {
    const response = await fetch(url, {
        credentials: "include",
        ...options,
        headers: {
            ...(options.body
                ? { "Content-Type": "application/json" }
                : {}),
            ...(options.headers || {})
        }
    });

    if (response.status === 401) {
        throw new Error(
            "Your login session has expired. Please log in again."
        );
    }

    if (response.status === 403) {
        throw new Error(
            "Your account cannot access the kitchen system."
        );
    }

    if (!response.ok) {
        let message =
            `Request failed with status ${response.status}.`;

        try {
            const errorBody = await response.json();
            message = errorBody.message || errorBody.detail || message;
        } catch {
            // Response did not contain JSON.
        }

        throw new Error(message);
    }

    if (response.status === 204) {
        return null;
    }

    return response.json();
}

function getElapsedMinutes(createdAt) {
    const createdDate = new Date(createdAt);

    if (Number.isNaN(createdDate.getTime())) {
        return 0;
    }

    const elapsedMilliseconds =
        Date.now() - createdDate.getTime();

    return Math.max(
        0,
        Math.floor(elapsedMilliseconds / 60000)
    );
}

function formatElapsedTime(createdAt) {
    const minutes = getElapsedMinutes(createdAt);

    if (minutes <= 0) {
        return "Just now";
    }

    if (minutes === 1) {
        return "1 min ago";
    }

    if (minutes < 60) {
        return `${minutes} min ago`;
    }

    const hours = Math.floor(minutes / 60);
    const remainingMinutes = minutes % 60;

    return remainingMinutes > 0
        ? `${hours}h ${remainingMinutes}m ago`
        : `${hours}h ago`;
}

function getOrderTiming(order) {
    const createdAt = new Date(order.createdAt);
    const now = new Date();
    const estimatedMinutes = Math.max(1, Number(order.estimatedPrepMinutes || 10));
    const estimatedReadyAt = order.estimatedReadyAt
        ? new Date(order.estimatedReadyAt)
        : new Date(createdAt.getTime() + estimatedMinutes * 60000);
    const waitingMinutes = Number.isNaN(createdAt.getTime())
        ? 0
        : Math.max(0, Math.floor((now.getTime() - createdAt.getTime()) / 60000));
    const remainingMinutes = Number.isNaN(estimatedReadyAt.getTime())
        ? 0
        : Math.ceil((estimatedReadyAt.getTime() - now.getTime()) / 60000);
    return {createdAt, estimatedReadyAt, estimatedMinutes, waitingMinutes, remainingMinutes};
}

function formatClock(value) {
    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) return "--";
    return date.toLocaleTimeString([], {hour: "2-digit", minute: "2-digit"});
}

function getUrgencyClass(order) {
    const timing = getOrderTiming(order);
    const status = normalizeStatus(order.orderStatus);

    if (timing.remainingMinutes < 0) return "urgent";
    if (timing.remainingMinutes <= 3) return "due-soon";
    if (status === "NEW" && timing.waitingMinutes <= 2) return "new-order";
    if (status === "PREPARING") return "processing";
    return "";
}

function renderTimingSummary(order) {
    const timing = getOrderTiming(order);
    let statusClass = "normal";
    let statusText = `~${Math.max(0, timing.remainingMinutes)} min remaining`;
    if (timing.remainingMinutes < 0) {
        statusClass = "late";
        statusText = `LATE BY ${Math.abs(timing.remainingMinutes)} MIN`;
    } else if (timing.remainingMinutes <= 3) {
        statusClass = "due";
        statusText = `DUE SOON · ${timing.remainingMinutes} MIN`;
    }
    return `
        <div class="kitchen-timing ${statusClass}">
            <span><b>Ordered</b>${formatClock(timing.createdAt)}</span>
            <span><b>Waiting</b>${timing.waitingMinutes} min</span>
            <span><b>Estimated</b>~${timing.estimatedMinutes} min</span>
            <span><b>Expected</b>${formatClock(timing.estimatedReadyAt)}</span>
            <strong>${statusText}</strong>
        </div>
    `;
}

function updateMetrics() {
    const newCount = state.orders.filter(
        (order) =>
            normalizeStatus(order.orderStatus) === "NEW"
    ).length;

    const preparingCount = state.orders.filter(
        (order) =>
            normalizeStatus(order.orderStatus) ===
            "PREPARING"
    ).length;

    elements.newOrderCount.textContent =
        String(newCount);

    elements.preparingOrderCount.textContent =
        String(preparingCount);

    elements.activeOrderCount.textContent =
        String(state.orders.length);
}

function getFilteredOrders() {
    const search =
        state.searchText.trim().toLowerCase();

    return state.orders.filter((order) => {
        const status =
            normalizeStatus(order.orderStatus);

        const statusMatches =
            state.selectedStatus === "ALL" ||
            status === state.selectedStatus;

        const searchableText = [
            order.orderId,
            order.tableNumber,
            order.waiterName,
            order.waiterUsername,
            status,
            ...(Array.isArray(order.items)
                ? order.items.map(
                    (item) => item.menuItemName
                )
                : [])
        ]
            .join(" ")
            .toLowerCase();

        const searchMatches =
            !search ||
            searchableText.includes(search);

        return statusMatches && searchMatches;
    });
}

function renderOrders() {
    updateMetrics();

    const filteredOrders = getFilteredOrders();

    if (filteredOrders.length === 0) {
        elements.ordersContainer.innerHTML = `
            <div class="empty-state">
                No active kitchen tickets match this view.
            </div>
        `;

        return;
    }

    elements.ordersContainer.innerHTML =
        filteredOrders
            .map((order) => {
                const status =
                    normalizeStatus(order.orderStatus);

                const urgencyClass =
                    getUrgencyClass(order);

                const actionText =
                    status === "NEW"
                        ? "Start Cooking"
                        : "Mark as Ready";

                const actionClass =
                    status === "NEW"
                        ? "start"
                        : "ready";

                const nextStatus =
                    status === "NEW"
                        ? "PREPARING"
                        : "READY";

                const itemsHtml =
                    Array.isArray(order.items) &&
                    order.items.length > 0
                        ? order.items
                            .map((item) => `
                                  <div class="order-item">
                                      <span class="item-quantity">
                                          ${item.quantity}×
                                      </span>

                                      <div class="item-copy">
                                          <span class="item-name">
                                              ${escapeHtml(
                                item.menuItemName
                            )}
                                          </span>
                                          <span class="item-prep-time">⏱ ~${Number(item.preparationMinutes || 10)} min</span>

                                          ${
                                item.note
                                    ? `
                                                      <span class="item-note">
                                                          ${escapeHtml(
                                        item.note
                                    )}
                                                      </span>
                                                  `
                                    : ""
                            }
                                      </div>
                                  </div>
                              `)
                            .join("")
                        : `
                            <div class="empty-state">
                                No items found for this order.
                            </div>
                        `;

                return `
                    <article
                        class="order-card ${urgencyClass}"
                        id="order-card-${order.orderId}"
                    >
                        <div class="order-header">

                            <div class="order-table">
                                <h3>
                                    ${escapeHtml(
                    order.tableNumber
                )}
                                </h3>

                                <span class="order-number">
                                    Order #${order.orderId}
                                </span>
                            </div>

                            <span
                                class="timer-badge"
                                data-created-at="${escapeAttribute(
                    order.createdAt
                )}"
                                data-estimated-ready-at="${escapeAttribute(order.estimatedReadyAt || "")}"
                            >
                                Waiting ${getElapsedMinutes(order.createdAt)} min
                            </span>

                        </div>

                        <div class="order-meta">
                            <span>
                                Waiter:
                                ${escapeHtml(
                    order.waiterName ||
                    order.waiterUsername ||
                    "Unknown"
                )}
                            </span>

                            <span class="status-label">
                                ${status}
                            </span>
                        </div>

                        ${renderTimingSummary(order)}

                        <div class="order-items">
                            ${itemsHtml}
                        </div>

                        <div class="order-footer">
                            <button
                                class="order-action-button ${actionClass}"
                                type="button"
                                data-order-id="${order.orderId}"
                                data-next-status="${nextStatus}"
                            >
                                ${actionText}
                            </button>
                        </div>
                    </article>
                `;
            })
            .join("");

    elements.ordersContainer
        .querySelectorAll("[data-order-id]")
        .forEach((button) => {
            button.addEventListener(
                "click",
                async () => {
                    await updateOrderStatus(
                        Number(button.dataset.orderId),
                        button.dataset.nextStatus,
                        button
                    );
                }
            );
        });
}

async function loadOrders(showLoading = false) {
    if (state.refreshInProgress) {
        return;
    }

    state.refreshInProgress = true;
    elements.refreshButton.classList.add("loading");

    if (showLoading) {
        elements.ordersContainer.innerHTML = `
            <div class="loading-state">
                Loading kitchen orders...
            </div>
        `;
    }

    try {
        const orders = await apiFetch(API.orders);

        state.orders = Array.isArray(orders)
            ? orders
            : [];

        setConnectionStatus(
            "online",
            "Connected to Spring Boot"
        );

        renderOrders();
    } catch (error) {
        console.error(
            "Kitchen order loading error:",
            error
        );

        setConnectionStatus(
            "offline",
            "Server connection failed"
        );

        if (showLoading || state.orders.length === 0) {
            elements.ordersContainer.innerHTML = `
                <div class="error-state">
                    ${escapeHtml(error.message)}
                </div>
            `;
        }

        showToast(error.message, "error");
    } finally {
        state.refreshInProgress = false;
        elements.refreshButton.classList.remove("loading");
    }
}

async function updateOrderStatus(
    orderId,
    nextStatus,
    button
) {
    const originalText = button.textContent;

    button.disabled = true;
    button.textContent = "Saving...";

    try {
        const updatedOrder = await apiFetch(
            API.updateStatus(orderId),
            {
                method: "PUT",
                body: JSON.stringify({
                    status: nextStatus
                })
            }
        );

        if (nextStatus === "READY") {
            const card = document.getElementById(
                `order-card-${orderId}`
            );

            if (card) {
                card.classList.add("removing");
            }

            showToast(
                `Order #${orderId} is ready. The waiter can now serve it.`,
                "success"
            );

            window.setTimeout(async () => {
                await loadOrders(false);
            }, 260);
        } else {
            showToast(
                `Order #${orderId} is now preparing.`,
                "success"
            );

            const orderIndex = state.orders.findIndex(
                (order) =>
                    Number(order.orderId) ===
                    Number(orderId)
            );

            if (orderIndex >= 0) {
                state.orders[orderIndex] = {
                    ...state.orders[orderIndex],
                    ...updatedOrder,
                    orderStatus: "PREPARING"
                };
            }

            renderOrders();
        }
    } catch (error) {
        console.error(
            "Kitchen status update error:",
            error
        );

        button.disabled = false;
        button.textContent = originalText;

        showToast(error.message, "error");
    }
}

function updateVisibleTimers() {
    document
        .querySelectorAll("[data-created-at]")
        .forEach((timer) => {
            timer.textContent =
                `Waiting ${getElapsedMinutes(timer.dataset.createdAt)} min`;
        });
}

function showToast(message, type = "") {
    window.clearTimeout(toastTimer);

    elements.toastMessage.textContent = message;
    elements.toastMessage.className =
        type
            ? `toast-message show ${type}`
            : "toast-message show";

    toastTimer = window.setTimeout(() => {
        elements.toastMessage.className =
            "toast-message";
    }, 3500);
}

async function logout() {
    elements.logoutButton.disabled = true;
    elements.logoutButton.textContent =
        "Logging out...";

    try {
        await fetch(API.logout, {
            method: "POST",
            credentials: "include"
        });
    } finally {
        sessionStorage.removeItem(
            "restaurantUser"
        );

        window.location.href = "/";
    }
}

function bindEvents() {
    elements.refreshButton.addEventListener(
        "click",
        () => loadOrders(true)
    );

    elements.searchInput.addEventListener(
        "input",
        () => {
            state.searchText =
                elements.searchInput.value;

            renderOrders();
        }
    );

    elements.statusTabs.forEach((button) => {
        button.addEventListener("click", () => {
            state.selectedStatus =
                button.dataset.status;

            elements.statusTabs.forEach(
                (tab) => {
                    tab.classList.toggle(
                        "active",
                        tab === button
                    );
                }
            );

            renderOrders();
        });
    });

    elements.profileButton.addEventListener(
        "click",
        (event) => {
            event.stopPropagation();

            const opening =
                !elements.profileMenu
                    .classList
                    .contains("show");

            elements.profileMenu.classList.toggle(
                "show",
                opening
            );

            elements.profileButton.setAttribute(
                "aria-expanded",
                String(opening)
            );
        }
    );

    elements.profileMenu.addEventListener(
        "click",
        (event) => {
            event.stopPropagation();
        }
    );

    document.addEventListener("click", () => {
        elements.profileMenu.classList.remove(
            "show"
        );

        elements.profileButton.setAttribute(
            "aria-expanded",
            "false"
        );
    });

    elements.logoutButton.addEventListener(
        "click",
        logout
    );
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
    return escapeHtml(value)
        .replaceAll("`", "&#096;");
}

async function initializeKitchen() {
    renderProfile();
    bindEvents();
    await loadProfile();
    await loadOrders(true);

    window.setInterval(
        () => loadOrders(false),
        5000
    );

    window.setInterval(
        updateVisibleTimers,
        30000
    );

    window.setInterval(sendHeartbeat, 60000);
}

document.addEventListener("DOMContentLoaded", initializeKitchen);