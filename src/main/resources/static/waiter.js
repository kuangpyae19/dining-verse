document.addEventListener(
    "DOMContentLoaded",
    initializeWaiter
);

const API = {
    tables: "/api/waiter/tables",
    reservations: "/api/waiter/reservations",
    menu: "/api/waiter/menu",
    createOrder: "/api/waiter/orders",
    myOrders: "/api/waiter/my-orders",

    served: function (orderId) {
        return `/api/waiter/orders/${orderId}/served`;
    },

    profile: "/api/auth/me",
    heartbeat: "/api/auth/heartbeat",
    logout: "/api/auth/logout"
};

const state = {
    tables: [],
    reservations: [],
    menuItems: [],
    orders: [],

    selectedTableId: null,
    selectedCategory: "ALL",
    searchText: "",

    cart: []
};

const elements = {
    views: {
        floor: document.getElementById("floor-view"),
        menu: document.getElementById("menu-view"),
        orders: document.getElementById("orders-view")
    },

    navButtons:
        document.querySelectorAll(".nav-button"),

    tableGrid:
        document.getElementById("table-grid"),

    tableSelect:
        document.getElementById("table-select"),

    reservationWarning:
        document.getElementById("reservation-warning"),

    refreshTablesButton:
        document.getElementById(
            "refresh-tables-button"
        ),

    menuGrid:
        document.getElementById("menu-grid"),

    categoryTabs:
        document.getElementById("category-tabs"),

    menuSearch:
        document.getElementById("menu-search"),

    orderList:
        document.getElementById("order-list"),

    orderCount:
        document.getElementById("order-count"),

    refreshOrdersButton:
        document.getElementById(
            "refresh-orders-button"
        ),

    ticketPanel:
        document.getElementById("ticket-panel"),

    closeTicketButton:
        document.getElementById(
            "close-ticket-button"
        ),

    mobileTicketButton:
        document.getElementById(
            "mobile-ticket-button"
        ),

    mobileCartCount:
        document.getElementById(
            "mobile-cart-count"
        ),

    selectedTableDetails:
        document.getElementById(
            "selected-table-details"
        ),

    ticketItems:
        document.getElementById("ticket-items"),

    ticketSubtotal:
        document.getElementById(
            "ticket-subtotal"
        ),

    ticketEstimate:
        document.getElementById(
            "ticket-estimate"
        ),

    ticketMessage:
        document.getElementById(
            "ticket-message"
        ),

    submitOrderButton:
        document.getElementById(
            "submit-order-button"
        ),

    connectionDot:
        document.getElementById("connection-dot"),

    connectionText:
        document.getElementById("connection-text"),

    waiterAvatar:
        document.getElementById("waiter-avatar"),

    waiterName:
        document.getElementById("waiter-name"),

    waiterUsername:
        document.getElementById("waiter-username"),

    profileButton:
        document.getElementById("waiter-profile-button"),

    profileMenu:
        document.getElementById("waiter-profile-menu"),

    profileRole:
        document.getElementById("waiter-profile-role"),

    accountStatus:
        document.getElementById("waiter-account-status"),

    presenceStatus:
        document.getElementById("waiter-presence-status"),

    logoutButton:
        document.getElementById("logout-button"),

    toast:
        document.getElementById("toast-message")
};

let toastTimer = null;

async function initializeWaiter() {
    renderProfile();
    bindEvents();
    renderCart();
    await loadProfile();

    /*
     * These requests are independent.
     *
     * A missing reservation endpoint will not stop
     * tables, menu, or orders from loading.
     */
    await Promise.allSettled([
        loadFloorData(true),
        loadMenu(),
        loadOrders(true)
    ]);

    window.setInterval(
        function () {
            loadOrders(false);
        },
        5000
    );

    window.setInterval(
        function () {
            loadFloorData(false);
        },
        10000
    );

    /* Manager menu changes appear without reloading the waiter page. */
    window.setInterval(
        function () {
            loadMenu(false);
        },
        10000
    );

    window.setInterval(sendHeartbeat, 60000);
}

function readUser() {
    try {
        const saved =
            sessionStorage.getItem("restaurantUser");

        if (!saved) {
            return {
                username: "waiter",
                fullName: "Waiter",
                role: "WAITER"
            };
        }

        return JSON.parse(saved);

    } catch (error) {
        return {
            username: "waiter",
            fullName: "Waiter",
            role: "WAITER"
        };
    }
}

function renderProfile() {
    renderProfileData(readUser());
}

async function loadProfile() {
    try {
        const profile = await apiFetch(API.profile);
        sessionStorage.setItem("restaurantUser", JSON.stringify(profile));
        renderProfileData(profile);
    } catch (error) {
        console.warn("Could not load waiter profile.", error);
    }
}

async function sendHeartbeat() {
    try {
        const profile = await apiFetch(API.heartbeat, { method: "POST" });
        renderProfileData(profile);
    } catch (error) {
        setConnectionStatus("offline", "Disconnected");
    }
}

function renderProfileData(user) {
    const displayName = user.fullName || user.username || "Waiter";
    elements.waiterName.textContent = displayName;
    elements.waiterUsername.textContent = user.username || "waiter";
    elements.waiterAvatar.textContent = displayName.trim().charAt(0).toUpperCase() || "W";
    elements.profileRole.textContent = user.role || "WAITER";
    elements.accountStatus.textContent = user.active === false ? "DISABLED" : "ACTIVE";
    elements.presenceStatus.textContent = user.online === false ? "OFFLINE" : "ONLINE";
}

async function apiFetch(url, options = {}) {
    const response = await fetch(url, {
        credentials: "include",

        ...options,

        headers: {
            ...(options.body
                ? {
                    "Content-Type":
                        "application/json"
                }
                : {}),

            ...(options.headers || {})
        }
    });

    let body = null;

    try {
        body = await response.json();
    } catch (error) {
        body = null;
    }

    if (response.status === 401) {
        throw new Error(
            "Your login session has expired."
        );
    }

    if (response.status === 403) {
        throw new Error(
            "Your account cannot access this function."
        );
    }

    if (!response.ok) {
        throw new Error(
            body?.message ||
            body?.detail ||
            `Request failed with status ${response.status}.`
        );
    }

    return body;
}

/* Floor and reservations */

async function loadFloorData(showLoading) {
    if (showLoading) {
        elements.tableGrid.innerHTML = `
            <div class="loading-state">
                Loading restaurant tables...
            </div>
        `;
    }

    const results = await Promise.allSettled([
        apiFetch(API.tables),
        apiFetch(API.reservations)
    ]);

    const tableResult = results[0];
    const reservationResult = results[1];

    if (tableResult.status === "fulfilled") {
        state.tables =
            normalizeArray(tableResult.value);

        setConnectionStatus(
            "online",
            "Connected"
        );
    } else {
        state.tables = [];

        elements.tableGrid.innerHTML = `
            <div class="error-state">
                ${escapeHtml(
            tableResult.reason.message
        )}
            </div>
        `;

        setConnectionStatus(
            "offline",
            "Table API failed"
        );
    }

    if (reservationResult.status === "fulfilled") {
        state.reservations =
            normalizeArray(
                reservationResult.value
            );

        elements.reservationWarning
            .classList.remove("show");

        elements.reservationWarning.textContent = "";
    } else {
        /*
         * Do not stop the table interface.
         */
        state.reservations = [];

        elements.reservationWarning.textContent =
            "Reservation information is temporarily unavailable. Tables and menu can still be used.";

        elements.reservationWarning
            .classList.add("show");
    }

    if (tableResult.status === "fulfilled") {
        renderTables();
        renderTableSelect();
        renderSelectedTable();
    }
}

function normalizeArray(value) {
    if (Array.isArray(value)) {
        return value;
    }

    if (Array.isArray(value?.content)) {
        return value.content;
    }

    if (Array.isArray(value?.tables)) {
        return value.tables;
    }

    if (Array.isArray(value?.reservations)) {
        return value.reservations;
    }

    if (Array.isArray(value?.orders)) {
        return value.orders;
    }

    return [];
}

function normalizeStatus(value) {
    return String(value || "")
        .trim()
        .toUpperCase();
}

function getBlockingReservation(table) {
    if (table.reservationId) {
        return {
            id: table.reservationId,
            tableId: table.id,
            tableNumber: table.tableNumber,

            customerName:
            table.reservationCustomerName,

            guestCount:
            table.reservationGuestCount,

            reservationAt:
            table.reservationAt,

            currentlyBlockingTable: true
        };
    }

    return state.reservations.find(
        function (reservation) {
            return (
                    Number(reservation.tableId) ===
                    Number(table.id)
                ) &&
                reservation.currentlyBlockingTable === true;
        }
    );
}

function getUpcomingReservation(tableId) {
    const now = new Date();

    return state.reservations
        .filter(function (reservation) {
            return (
                    Number(reservation.tableId) ===
                    Number(tableId)
                ) &&
                !reservation.currentlyBlockingTable &&
                new Date(reservation.reservationAt) > now;
        })
        .sort(function (first, second) {
            return (
                new Date(first.reservationAt) -
                new Date(second.reservationAt)
            );
        })[0] || null;
}

function getEffectiveStatus(table) {
    const status =
        normalizeStatus(table.status);

    if (status === "OCCUPIED") {
        return "OCCUPIED";
    }

    if (
        status === "RESERVED" ||
        getBlockingReservation(table)
    ) {
        return "RESERVED";
    }

    return "AVAILABLE";
}

function renderTables() {
    if (state.tables.length === 0) {
        elements.tableGrid.innerHTML = `
            <div class="empty-state">
                No restaurant tables were found.
            </div>
        `;

        return;
    }

    elements.tableGrid.innerHTML =
        state.tables
            .map(function (table) {
                const status =
                    getEffectiveStatus(table);

                const selected =
                    Number(table.id) ===
                    Number(state.selectedTableId);

                const blockingReservation =
                    getBlockingReservation(table);

                const upcomingReservation =
                    getUpcomingReservation(table.id);

                let reservationHtml = "";

                if (
                    status === "RESERVED" &&
                    blockingReservation
                ) {
                    reservationHtml = `
                        <div class="reservation-details">

                            <strong>
                                Reserved for
                                ${escapeHtml(
                        blockingReservation.customerName
                    )}
                            </strong>

                            <span>
                                ${escapeHtml(
                        formatReservationTime(
                            blockingReservation.reservationAt
                        )
                    )}
                            </span>

                            <span>
                                ${
                        blockingReservation.guestCount ||
                        0
                    }
                                guests
                            </span>

                        </div>
                    `;
                } else if (upcomingReservation) {
                    reservationHtml = `
                        <div class="upcoming-reservation">

                            <strong>
                                Upcoming reservation
                            </strong>

                            <span>
                                ${escapeHtml(
                        upcomingReservation.customerName
                    )}
                            </span>

                            <span>
                                ${escapeHtml(
                        formatReservationTime(
                            upcomingReservation.reservationAt
                        )
                    )}
                                ·
                                ${
                        upcomingReservation.guestCount ||
                        0
                    }
                                guests
                            </span>

                        </div>
                    `;
                }

                return `
                    <button
                        class="table-card ${
                    status.toLowerCase()
                } ${
                    selected ? "selected" : ""
                }"
                        type="button"
                        data-table-id="${table.id}"
                    >

                        <div class="table-card-top">

                            <span class="table-number">
                                ${escapeHtml(
                    table.tableNumber
                )}
                            </span>

                            <span
                                class="table-status ${
                    status.toLowerCase()
                }"
                            >
                                ${status}
                            </span>

                        </div>

                        ${reservationHtml}

                    </button>
                `;
            })
            .join("");
}

function renderTableSelect() {
    elements.tableSelect.innerHTML = `
        <option value="">
            Choose table
        </option>

        ${
        state.tables
            .map(function (table) {
                const status =
                    getEffectiveStatus(table);

                const disabled =
                    status === "RESERVED"
                        ? "disabled"
                        : "";

                return `
                        <option
                            value="${table.id}"
                            ${disabled}
                        >
                            ${escapeHtml(
                    table.tableNumber
                )}
                            — ${status}
                        </option>
                    `;
            })
            .join("")
    }
    `;

    if (state.selectedTableId !== null) {
        elements.tableSelect.value =
            String(state.selectedTableId);
    }
}

function selectTable(tableId) {
    const table = state.tables.find(
        function (currentTable) {
            return Number(currentTable.id) ===
                Number(tableId);
        }
    );

    if (!table) {
        showToast(
            "Restaurant table was not found.",
            "error"
        );

        return;
    }

    const status =
        getEffectiveStatus(table);

    if (status === "RESERVED") {
        const reservation =
            getBlockingReservation(table);

        showToast(
            reservation
                ? `${table.tableNumber} is reserved for ${reservation.customerName}.`
                : `${table.tableNumber} is currently reserved.`,
            "error"
        );

        return;
    }

    /*
     * AVAILABLE and OCCUPIED are both selectable.
     */
    state.selectedTableId =
        Number(tableId);

    elements.tableSelect.value =
        String(tableId);

    renderTables();
    renderSelectedTable();
    updateSubmitButton();
    switchView("menu");
}

function renderSelectedTable() {
    const table = state.tables.find(
        function (currentTable) {
            return Number(currentTable.id) ===
                Number(state.selectedTableId);
        }
    );

    if (!table) {
        elements.selectedTableDetails.textContent =
            "No table selected";

        return;
    }

    const status = getEffectiveStatus(table);

    const upcomingReservation =
        getUpcomingReservation(table.id);

    let text =
        `${table.tableNumber} selected · ${status}`;

    if (upcomingReservation) {
        text +=
            ` · Upcoming ${formatReservationTime(
                upcomingReservation.reservationAt
            )}`;
    }

    elements.selectedTableDetails.textContent =
        text;
}

/* Menu */

async function loadMenu(showLoading = true) {
    if (showLoading) {
        elements.menuGrid.innerHTML = `
        <div class="loading-state">
            Loading menu...
        </div>
        `;
    }

    try {
        state.menuItems =
            normalizeArray(
                await apiFetch(API.menu)
            );

        renderCategoryTabs();
        renderMenu();

    } catch (error) {
        elements.menuGrid.innerHTML = `
            <div class="error-state">
                ${escapeHtml(error.message)}
            </div>
        `;
    }
}

function getCategoryName(item) {
    if (
        item.category &&
        typeof item.category === "object"
    ) {
        return item.category.name || "Other";
    }

    return item.category || "Other";
}

function renderCategoryTabs() {
    const categories = [
        "ALL",
        ...new Set(
            state.menuItems.map(
                getCategoryName
            )
        )
    ];

    elements.categoryTabs.innerHTML =
        categories
            .map(function (category) {
                return `
                    <button
                        class="category-tab ${
                    state.selectedCategory ===
                    category
                        ? "active"
                        : ""
                }"
                        type="button"
                        data-category="${escapeAttribute(
                    category
                )}"
                    >
                        ${
                    category === "ALL"
                        ? "All Items"
                        : escapeHtml(category)
                }
                    </button>
                `;
            })
            .join("");
}

function renderMenu() {
    const search =
        state.searchText.toLowerCase().trim();

    const filtered =
        state.menuItems.filter(
            function (item) {
                const category =
                    getCategoryName(item);

                const categoryMatches =
                    state.selectedCategory === "ALL" ||
                    category === state.selectedCategory;

                const searchText = [
                    item.name,
                    item.description,
                    category
                ]
                    .join(" ")
                    .toLowerCase();

                return (
                    categoryMatches &&
                    (
                        !search ||
                        searchText.includes(search)
                    )
                );
            }
        );

    if (filtered.length === 0) {
        elements.menuGrid.innerHTML = `
            <div class="empty-state">
                No matching menu items.
            </div>
        `;

        return;
    }

    elements.menuGrid.innerHTML =
        filtered
            .map(function (item) {
                const category =
                    getCategoryName(item);

                const imageUrl = item.imageUrl || "/menu-images/menu-placeholder.svg";

                return `
                    <button
                        class="menu-card"
                        type="button"
                        data-menu-id="${item.id}"
                    >

                        <span class="menu-image-wrapper">
                            <img
                                class="menu-image"
                                src="${escapeAttribute(imageUrl)}"
                                alt="${escapeAttribute(item.name)}"
                                loading="lazy"
                            >
                        </span>

                        <span class="menu-category">
                            ${escapeHtml(category)}
                        </span>

                        <h3>
                            ${escapeHtml(item.name)}
                        </h3>

                        <p class="menu-description">
                            ${
                    item.description
                        ? escapeHtml(
                            item.description
                        )
                        : "Prepared by the Dining Verse kitchen."
                }
                        </p>

                        <span class="menu-prep-time">⏱ ~${Number(item.preparationMinutes || 10)} min</span>

                        <div class="menu-card-footer">

                            <span class="menu-price">
                                ${formatMoney(
                    item.price
                )}
                            </span>

                            <span class="add-menu-item">
                                Add
                            </span>

                        </div>

                    </button>
                `;
            })
            .join("");
}

/* Cart */

function addToCart(menuItemId) {
    const menuItem =
        state.menuItems.find(
            function (item) {
                return Number(item.id) ===
                    Number(menuItemId);
            }
        );

    if (!menuItem) {
        return;
    }

    const existing =
        state.cart.find(
            function (item) {
                return Number(item.menuItemId) ===
                    Number(menuItemId);
            }
        );

    if (existing) {
        existing.quantity += 1;
    } else {
        state.cart.push({
            menuItemId: Number(menuItem.id),
            name: menuItem.name,
            price: Number(menuItem.price || 0),
            preparationMinutes: Number(menuItem.preparationMinutes || 10),
            quantity: 1,
            note: ""
        });
    }

    renderCart();
    openTicketOnSmallScreen();
}

function changeQuantity(
    menuItemId,
    amount
) {
    const item =
        state.cart.find(
            function (cartItem) {
                return Number(cartItem.menuItemId) ===
                    Number(menuItemId);
            }
        );

    if (!item) {
        return;
    }

    item.quantity += amount;

    if (item.quantity <= 0) {
        state.cart =
            state.cart.filter(
                function (cartItem) {
                    return (
                        Number(
                            cartItem.menuItemId
                        ) !==
                        Number(menuItemId)
                    );
                }
            );
    }

    renderCart();
}

function renderCart() {
    if (state.cart.length === 0) {
        elements.ticketItems.innerHTML = `
            <div class="empty-ticket">
                <strong>＋</strong>
                <span>
                    Select a table and add menu items.
                </span>
            </div>
        `;
    } else {
        elements.ticketItems.innerHTML =
            state.cart
                .map(function (item) {
                    return `
                        <div class="ticket-item">

                            <div>
                                <h4>
                                    ${escapeHtml(item.name)}
                                </h4>

                                <p>
                                    ${formatMoney(item.price)} each · ⏱ ~${Number(item.preparationMinutes || 10)} min
                                </p>
                            </div>

                            <div class="quantity-controls">

                                <button
                                    type="button"
                                    data-cart-action="decrease"
                                    data-menu-id="${item.menuItemId}"
                                >
                                    −
                                </button>

                                <span>
                                    ${item.quantity}
                                </span>

                                <button
                                    type="button"
                                    data-cart-action="increase"
                                    data-menu-id="${item.menuItemId}"
                                >
                                    +
                                </button>

                            </div>

                            <input
                                class="item-note"
                                type="text"
                                value="${escapeAttribute(
                        item.note
                    )}"
                                data-note-id="${item.menuItemId}"
                                placeholder="Kitchen note, e.g. no spicy"
                            >

                        </div>
                    `;
                })
                .join("");
    }

    const subtotal =
        state.cart.reduce(
            function (total, item) {
                return total +
                    item.price *
                    item.quantity;
            },
            0
        );

    const itemCount =
        state.cart.reduce(
            function (total, item) {
                return total + item.quantity;
            },
            0
        );

    elements.ticketSubtotal.textContent =
        formatMoney(subtotal);

    const estimatedMinutes = state.cart.reduce(
        function (max, item) {
            return Math.max(max, Number(item.preparationMinutes || 10));
        },
        0
    );
    if (elements.ticketEstimate) {
        elements.ticketEstimate.textContent = estimatedMinutes > 0
            ? `~${estimatedMinutes} min`
            : "--";
    }

    elements.mobileCartCount.textContent =
        String(itemCount);

    updateSubmitButton();
}

function updateSubmitButton() {
    elements.submitOrderButton.disabled =
        state.selectedTableId === null ||
        state.cart.length === 0;
}

async function submitOrder() {
    if (state.selectedTableId === null) {
        setTicketMessage(
            "Please select a table.",
            "error"
        );

        return;
    }

    if (state.cart.length === 0) {
        setTicketMessage(
            "Please add menu items.",
            "error"
        );

        return;
    }

    const table =
        state.tables.find(
            function (currentTable) {
                return Number(currentTable.id) ===
                    Number(state.selectedTableId);
            }
        );

    if (
        !table ||
        getEffectiveStatus(table) === "RESERVED"
    ) {
        setTicketMessage(
            "This table is currently reserved.",
            "error"
        );

        return;
    }

    elements.submitOrderButton.disabled = true;
    elements.submitOrderButton.textContent =
        "Sending...";

    try {
        const result =
            await apiFetch(
                API.createOrder,
                {
                    method: "POST",

                    body: JSON.stringify({
                        tableId:
                        state.selectedTableId,

                        items:
                            state.cart.map(
                                function (item) {
                                    return {
                                        menuItemId:
                                        item.menuItemId,

                                        quantity:
                                        item.quantity,

                                        note:
                                            item.note.trim()
                                    };
                                }
                            )
                    })
                }
            );

        state.cart = [];

        renderCart();

        setTicketMessage(
            `Order #${result?.orderId || ""} sent successfully.`,
            "success"
        );

        showToast(
            "Order was sent to the kitchen and cashier.",
            "success"
        );

        await Promise.allSettled([
            loadFloorData(false),
            loadOrders(false)
        ]);

        switchView("orders");

    } catch (error) {
        setTicketMessage(
            error.message,
            "error"
        );
    } finally {
        elements.submitOrderButton.textContent =
            "Send Order to Kitchen";

        updateSubmitButton();
    }
}

/* Orders */

async function loadOrders(showLoading) {
    if (showLoading) {
        elements.orderList.innerHTML = `
            <div class="loading-state">
                Loading active orders...
            </div>
        `;
    }

    try {
        state.orders =
            normalizeArray(
                await apiFetch(API.myOrders)
            );

        renderOrders();

    } catch (error) {
        elements.orderList.innerHTML = `
            <div class="error-state">
                ${escapeHtml(error.message)}
            </div>
        `;
    }
}

function renderOrders() {
    elements.orderCount.textContent =
        String(state.orders.length);

    if (state.orders.length === 0) {
        elements.orderList.innerHTML = `
            <div class="empty-state">
                You have no active unpaid orders.
            </div>
        `;

        return;
    }

    elements.orderList.innerHTML =
        state.orders
            .map(function (order) {
                const status =
                    normalizeStatus(
                        order.orderStatus
                    );

                const items =
                    Array.isArray(order.items)
                        ? order.items
                        : [];

                return `
                    <article class="order-card">

                        <div class="order-card-header">

                            <div>
                                <h3>
                                    Order #${order.orderId}
                                    ·
                                    ${escapeHtml(
                    order.tableNumber
                )}
                                </h3>

                                <p class="order-meta">
                                    ${escapeHtml(
                    formatDateTime(
                        order.createdAt
                    )
                )}
                                </p>
                            </div>

                            <span class="order-status">
                                ${status}
                            </span>

                        </div>

                        ${renderOrderTiming(order)}

                        <div class="order-items">

                            ${
                    items
                        .map(function (item) {
                            return `
                                            <div class="order-item-line">

                                                <span>
                                                    ${escapeHtml(
                                item.menuItemName
                            )}
                                                    ×
                                                    ${item.quantity}
                                                    <small class="order-item-prep">⏱ ${Number(item.preparationMinutes || 10)} min</small>
                                                </span>

                                                <span>
                                                    ${formatMoney(
                                item.subtotal
                            )}
                                                </span>

                                            </div>
                                        `;
                        })
                        .join("")
                }

                        </div>

                        <div class="order-card-footer">

                            <span class="order-total">
                                ${formatMoney(
                    order.totalAmount
                )}
                            </span>

                            ${
                    status === "READY"
                        ? `
                                        <button
                                            class="served-button"
                                            type="button"
                                            data-served-id="${order.orderId}"
                                        >
                                            Mark as Served
                                        </button>
                                    `
                        : `
                                        <span class="order-meta">
                                            ${
                            status === "SERVED"
                                ? "Waiting for cashier payment"
                                : "Kitchen is processing this ticket"
                        }
                                        </span>
                                    `
                }

                        </div>

                    </article>
                `;
            })
            .join("");
}

function getOrderTiming(order) {
    const createdAt = new Date(order.createdAt);
    const now = new Date();
    const estimatedMinutes = Math.max(1, Number(order.estimatedPrepMinutes || 10));
    const estimatedReadyAt = order.estimatedReadyAt
        ? new Date(order.estimatedReadyAt)
        : new Date(createdAt.getTime() + estimatedMinutes * 60000);
    const waitingEnd = order.servedAt ? new Date(order.servedAt) : now;
    const waitingMinutes = Number.isNaN(createdAt.getTime()) || Number.isNaN(waitingEnd.getTime())
        ? 0
        : Math.max(0, Math.floor((waitingEnd.getTime() - createdAt.getTime()) / 60000));
    const remainingMinutes = Number.isNaN(estimatedReadyAt.getTime())
        ? 0
        : Math.ceil((estimatedReadyAt.getTime() - now.getTime()) / 60000);
    return { createdAt, estimatedReadyAt, estimatedMinutes, waitingMinutes, remainingMinutes };
}

function formatClock(value) {
    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) return "--";
    return date.toLocaleTimeString([], {hour: "2-digit", minute: "2-digit"});
}

function renderOrderTiming(order) {
    const timing = getOrderTiming(order);
    const status = normalizeStatus(order.orderStatus);
    let timingClass = "normal";
    let timingText = `Remaining ~${Math.max(0, timing.remainingMinutes)} min`;

    if (status === "SERVED") {
        timingClass = "ready";
        timingText = `Served · total customer wait ${timing.waitingMinutes} min`;
    } else if (status === "READY") {
        const readyAt = order.readyAt ? new Date(order.readyAt) : new Date();
        const actual = Number.isNaN(timing.createdAt.getTime())
            ? timing.waitingMinutes
            : Math.max(0, Math.round((readyAt.getTime() - timing.createdAt.getTime()) / 60000));
        timingClass = "ready";
        timingText = `Ready · kitchen time ${actual} min`;
    } else if (timing.remainingMinutes < 0) {
        timingClass = "late";
        timingText = `Late by ${Math.abs(timing.remainingMinutes)} min`;
    } else if (timing.remainingMinutes <= 3) {
        timingClass = "due";
        timingText = `Due soon · ~${timing.remainingMinutes} min left`;
    }

    return `
        <div class="order-timing ${timingClass}">
            <span><b>Waiting</b> ${timing.waitingMinutes} min</span>
            <span><b>Estimated prep</b> ~${timing.estimatedMinutes} min</span>
            <span><b>Expected</b> ${escapeHtml(formatClock(timing.estimatedReadyAt))}</span>
            <strong>${escapeHtml(timingText)}</strong>
        </div>
    `;
}

async function markServed(
    orderId,
    button
) {
    button.disabled = true;
    button.textContent = "Saving...";

    try {
        await apiFetch(
            API.served(orderId),
            {
                method: "PUT"
            }
        );

        showToast(
            `Order #${orderId} marked as served.`,
            "success"
        );

        await loadOrders(false);

    } catch (error) {
        button.disabled = false;
        button.textContent =
            "Mark as Served";

        showToast(
            error.message,
            "error"
        );
    }
}

/* Events */

function bindEvents() {
    elements.navButtons.forEach(
        function (button) {
            button.addEventListener(
                "click",
                function () {
                    switchView(
                        button.dataset.view
                    );
                }
            );
        }
    );

    elements.refreshTablesButton
        .addEventListener(
            "click",
            function () {
                loadFloorData(true);
            }
        );

    elements.refreshOrdersButton
        .addEventListener(
            "click",
            function () {
                loadOrders(true);
            }
        );

    elements.tableGrid.addEventListener(
        "click",
        function (event) {
            const card =
                event.target.closest(
                    "[data-table-id]"
                );

            if (!card) {
                return;
            }

            selectTable(
                Number(card.dataset.tableId)
            );
        }
    );

    elements.tableSelect.addEventListener(
        "change",
        function () {
            const tableId =
                Number(elements.tableSelect.value);

            if (!tableId) {
                state.selectedTableId = null;

                renderTables();
                renderSelectedTable();
                updateSubmitButton();

                return;
            }

            selectTable(tableId);
        }
    );

    elements.categoryTabs.addEventListener(
        "click",
        function (event) {
            const button =
                event.target.closest(
                    "[data-category]"
                );

            if (!button) {
                return;
            }

            state.selectedCategory =
                button.dataset.category;

            renderCategoryTabs();
            renderMenu();
        }
    );

    elements.menuSearch.addEventListener(
        "input",
        function () {
            state.searchText =
                elements.menuSearch.value;

            renderMenu();
        }
    );

    elements.menuGrid.addEventListener(
        "error",
        function (event) {
            const image = event.target.closest(".menu-image");

            if (!image || image.dataset.fallbackApplied === "true") {
                return;
            }

            image.dataset.fallbackApplied = "true";
            image.src = "/menu-images/menu-placeholder.svg";
        },
        true
    );

    elements.menuGrid.addEventListener(
        "click",
        function (event) {
            const card =
                event.target.closest(
                    "[data-menu-id]"
                );

            if (!card) {
                return;
            }

            addToCart(
                Number(card.dataset.menuId)
            );
        }
    );

    elements.ticketItems.addEventListener(
        "click",
        function (event) {
            const button =
                event.target.closest(
                    "[data-cart-action]"
                );

            if (!button) {
                return;
            }

            const amount =
                button.dataset.cartAction ===
                "increase"
                    ? 1
                    : -1;

            changeQuantity(
                Number(button.dataset.menuId),
                amount
            );
        }
    );

    elements.ticketItems.addEventListener(
        "input",
        function (event) {
            const input =
                event.target.closest(
                    "[data-note-id]"
                );

            if (!input) {
                return;
            }

            const item =
                state.cart.find(
                    function (cartItem) {
                        return Number(
                            cartItem.menuItemId
                        ) === Number(
                            input.dataset.noteId
                        );
                    }
                );

            if (item) {
                item.note = input.value;
            }
        }
    );

    elements.submitOrderButton
        .addEventListener(
            "click",
            submitOrder
        );

    elements.orderList.addEventListener(
        "click",
        function (event) {
            const button =
                event.target.closest(
                    "[data-served-id]"
                );

            if (!button) {
                return;
            }

            markServed(
                Number(button.dataset.servedId),
                button
            );
        }
    );

    elements.mobileTicketButton
        .addEventListener(
            "click",
            function () {
                elements.ticketPanel
                    .classList.add("open");
            }
        );

    elements.closeTicketButton
        .addEventListener(
            "click",
            function () {
                elements.ticketPanel
                    .classList.remove("open");
            }
        );

    elements.profileButton.addEventListener("click", function (event) {
        event.stopPropagation();
        const opening = !elements.profileMenu.classList.contains("show");
        elements.profileMenu.classList.toggle("show", opening);
        elements.profileButton.setAttribute("aria-expanded", String(opening));
    });

    elements.profileMenu.addEventListener("click", function (event) {
        event.stopPropagation();
    });

    document.addEventListener("click", function () {
        elements.profileMenu.classList.remove("show");
        elements.profileButton.setAttribute("aria-expanded", "false");
    });

    elements.logoutButton.addEventListener(
        "click",
        logout
    );
}

function switchView(viewName) {
    elements.navButtons.forEach(
        function (button) {
            button.classList.toggle(
                "active",
                button.dataset.view === viewName
            );
        }
    );

    Object.entries(elements.views)
        .forEach(
            function ([name, view]) {
                view.classList.toggle(
                    "active",
                    name === viewName
                );
            }
        );

    if (viewName === "orders") {
        loadOrders(false);
    }
}

function openTicketOnSmallScreen() {
    if (
        window.matchMedia(
            "(max-width: 900px)"
        ).matches
    ) {
        elements.ticketPanel
            .classList.add("open");
    }
}

function setConnectionStatus(
    status,
    message
) {
    elements.connectionDot.className =
        status;

    elements.connectionText.textContent =
        message;
}

function setTicketMessage(
    message,
    type
) {
    elements.ticketMessage.textContent =
        message;

    elements.ticketMessage.className =
        type
            ? `ticket-message ${type}`
            : "ticket-message";
}

function showToast(
    message,
    type
) {
    window.clearTimeout(toastTimer);

    elements.toast.textContent =
        message;

    elements.toast.className =
        type
            ? `toast-message show ${type}`
            : "toast-message show";

    toastTimer = window.setTimeout(
        function () {
            elements.toast.className =
                "toast-message";
        },
        3500
    );
}

async function logout() {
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

function formatMoney(value) {
    return `${Number(value || 0)
        .toLocaleString("en-US")} MMK`;
}

function formatReservationTime(value) {
    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return String(value || "");
    }

    return new Intl.DateTimeFormat(
        "en-US",
        {
            day: "numeric",
            month: "short",
            year: "numeric",
            hour: "numeric",
            minute: "2-digit"
        }
    ).format(date);
}

function formatDateTime(value) {
    if (!value) {
        return "";
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return String(value);
    }

    return new Intl.DateTimeFormat(
        "en-US",
        {
            month: "short",
            day: "numeric",
            hour: "numeric",
            minute: "2-digit"
        }
    ).format(date);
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