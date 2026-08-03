document.addEventListener("DOMContentLoaded", function () {

    /*
     * Change these values only when your backend uses
     * different API paths or payment enum names.
     */
    const API = {
        tables: "/api/cashier/tables",
        orders: "/api/cashier/orders",

        payTable: function (tableId) {
            return `/api/cashier/tables/${tableId}/pay`;
        },

        reservations: "/api/cashier/reservations",

        reservation: function (reservationId) {
            return `/api/cashier/reservations/${reservationId}`;
        },

        cancelReservation: function (reservationId) {
            return `/api/cashier/reservations/${reservationId}/cancel`;
        },

        checkInReservation: function (reservationId) {
            return `/api/cashier/reservations/${reservationId}/check-in`;
        },

        profile: "/api/auth/me",
        heartbeat: "/api/auth/heartbeat",
        logout: "/api/auth/logout"
    };

    /*
     * Adjust DIGITAL when your Java PaymentMethod enum
     * uses another value such as MOBILE or KBZPAY.
     */
    const PAYMENT_METHOD = {
        CASH: "CASH",
        DIGITAL: "MOBILE_PAY"
    };

    const TAX_RATE = 0.05;

    // Track voucher print lock state
    let isVoucherPrinted = false;

    const state = {
        tables: [],
        orders: [],
        reservations: [],

        selectedTableId: null,
        selectedOrderId: null,
        selectedReservationId: null,

        loading: false
    };

    const elements = {
        floorGrid:
            document.getElementById("floorplan-grid-target"),

        reservationList:
            document.getElementById("reservation-list-container"),

        floorPane:
            document.getElementById("pane-floorplan"),

        billingPane:
            document.getElementById("pane-billing-workspace"),

        refreshButton:
            document.getElementById("cashier-refresh-btn"),

        connectionDot:
            document.getElementById("connection-dot"),

        connectionText:
            document.getElementById("connection-text"),

        unpaidOrderCount:
            document.getElementById("unpaid-order-count"),

        reservationCount:
            document.getElementById("reservation-count"),

        profileButton:
            document.getElementById("profileBtn"),

        profileDropdown:
            document.getElementById("profileDropdown"),

        profileAvatar:
            document.getElementById("cashier-profile-avatar"),

        profileName:
            document.getElementById("cashier-profile-name"),

        profileRole:
            document.getElementById("cashier-profile-role"),

        profileUsername:
            document.getElementById("cashier-profile-username"),

        accountStatus:
            document.getElementById("cashier-account-status"),

        presenceStatus:
            document.getElementById("cashier-presence-status"),

        logoutButton:
            document.getElementById("cashier-logout-btn"),

        reservationForm:
            document.getElementById("reservation-crud-form"),

        reservationIdInput:
            document.getElementById("crud-reservation-id"),

        reservationTableIdInput:
            document.getElementById("crud-table-id"),

        reservationNameInput:
            document.getElementById("crud-guest-name"),

        reservationPhoneInput:
            document.getElementById("crud-guest-phone"),

        reservationGuestInput:
            document.getElementById("crud-pax"),

        reservationDateInput:
            document.getElementById("crud-reservation-date"),

        reservationTimeInput:
            document.getElementById("crud-reservation-time"),

        reservationMessage:
            document.getElementById(
                "reservation-validation-message"
            ),

        reservationTitle:
            document.getElementById("crudModalTitle"),

        saveReservationButton:
            document.getElementById("btn-save-reservation"),

        cancelReservationButton:
            document.getElementById("btn-delete-reservation"),

        checkInReservationButton:
            document.getElementById("btn-check-in-reservation"),

        backButton:
            document.getElementById("nav-floorplan-back-btn"),

        checkoutButton:
            document.getElementById("checkout-paid-btn"),

        cashButton:
            document.getElementById("tender-cash-btn"),

        digitalButton:
            document.getElementById("tender-digital-btn"),

        printButton:
            document.getElementById("print-receipt-btn"),

        toast:
            document.getElementById("cashier-toast")
    };

    const reservationModal =
        new bootstrap.Modal(
            document.getElementById("reservationCrudModal")
        );

    const paymentModal =
        new bootstrap.Modal(
            document.getElementById("paymentMediumModal")
        );

    let toastTimer = null;

    /*
     * Starts the cashier page.
     */
    initializeCashier();

    async function initializeCashier() {

        renderLoggedInCashier();
        bindStaticEvents();
        await loadProfile();

        setMinimumReservationDate();

        await refreshCashierData(true);

        /*
         * Refresh tables, orders and reservations
         * every 10 seconds.
         */
        window.setInterval(function () {
            refreshCashierData(false);
        }, 10000);

        window.setInterval(sendHeartbeat, 60000);
    }

    /*
     * Gets cashier information saved during login.
     */
    function getLoggedInUser() {

        try {
            const savedUser =
                sessionStorage.getItem("restaurantUser");

            if (!savedUser) {
                return {
                    username: "cashier",
                    fullName: "Cashier",
                    role: "CASHIER"
                };
            }

            return JSON.parse(savedUser);

        } catch (error) {

            console.warn(
                "Could not read cashier session data.",
                error
            );

            return {
                username: "cashier",
                fullName: "Cashier",
                role: "CASHIER"
            };
        }
    }

    function renderLoggedInCashier() {
        renderProfileData(getLoggedInUser());
    }

    async function loadProfile() {
        try {
            const profile = await apiFetch(API.profile);
            sessionStorage.setItem("restaurantUser", JSON.stringify(profile));
            renderProfileData(profile);
        } catch (error) {
            console.warn("Could not load cashier profile.", error);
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
        const displayName = user.fullName || user.username || "Cashier";
        elements.profileName.textContent = displayName;
        elements.profileUsername.textContent = user.username || "cashier";
        elements.profileRole.textContent = user.role || "CASHIER";
        elements.profileAvatar.textContent = displayName.trim().charAt(0).toUpperCase() || "C";
        elements.accountStatus.textContent = user.active === false ? "DISABLED" : "ACTIVE";
        elements.presenceStatus.textContent = user.online === false ? "OFFLINE" : "ONLINE";

        const tapeOp = document.getElementById("tape-operator");
        if (tapeOp) tapeOp.textContent = displayName;
    }

    /*
     * Fetch helper for Spring Boot.
     */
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

        let responseBody = null;

        try {
            responseBody = await response.json();
        } catch (error) {
            responseBody = null;
        }

        if (response.status === 401) {
            throw new Error(
                "Your login session has expired."
            );
        }

        if (response.status === 403) {
            throw new Error(
                "Your account cannot access the cashier system."
            );
        }

        if (!response.ok) {
            throw new Error(
                responseBody?.message ||
                responseBody?.detail ||
                `Request failed with status ${response.status}.`
            );
        }

        return responseBody;
    }

    /*
     * Loads all cashier data.
     */
    async function refreshCashierData(showLoading) {
        if (state.loading) return;
        state.loading = true;
        elements.refreshButton.disabled = true;

        if (showLoading) {
            elements.floorGrid.innerHTML = `<div class="cashier-loading-state">Loading restaurant tables...</div>`;
            elements.reservationList.innerHTML = `<div class="cashier-loading-state">Loading reservations...</div>`;
        }

        const results = await Promise.allSettled([
            apiFetch(API.tables),
            apiFetch(API.orders),
            apiFetch(API.reservations)
        ]);

        const tableResult = results[0];
        const billResult = results[1];
        const reservationResult = results[2];

        if (tableResult.status === "fulfilled") {
            state.tables = normalizeArray(tableResult.value);
        } else if (showLoading || state.tables.length === 0) {
            elements.floorGrid.innerHTML = `<div class="cashier-error-state">${escapeHtml(tableResult.reason.message)}</div>`;
        }

        if (billResult.status === "fulfilled") {
            state.orders = normalizeTableBills(billResult.value);
        } else {
            state.orders = [];
            showToast(`Orders: ${billResult.reason.message}`, "error");
        }

        if (reservationResult.status === "fulfilled") {
            state.reservations = normalizeArray(reservationResult.value);
        } else {
            state.reservations = [];
            elements.reservationList.innerHTML = `<div class="cashier-error-state">${escapeHtml(reservationResult.reason.message)}</div>`;
        }

        if (tableResult.status === "fulfilled") {
            renderMetrics();
            renderFloorPlan();
        }
        if (reservationResult.status === "fulfilled") {
            renderReservationFeed();
        }

        const connected = tableResult.status === "fulfilled" && billResult.status === "fulfilled";
        setConnectionStatus(connected ? "online" : "offline", connected ? "Connected" : "Partial connection");

        state.loading = false;
        elements.refreshButton.disabled = false;
    }

    function normalizeTableBills(value) {
        const bills = normalizeArray(value);
        return bills.map(function (bill) {
            const orders = Array.isArray(bill.orders) ? bill.orders : [];
            const waiterNames = [...new Set(orders.map(order => order.waiterName).filter(Boolean))];
            return {
                orderId: bill.tableId,
                tableId: bill.tableId,
                tableNumber: bill.tableNumber,
                paymentStatus: "UNPAID",
                orderStatus: orders.some(order => order.orderStatus === "READY") ? "READY" : "OPEN",
                totalAmount: bill.totalAmount,
                createdAt: bill.oldestOrderAt,
                waiterName: waiterNames.length > 1 ? "Multiple Waiters" : (waiterNames[0] || "--"),
                waiterUsername: "",
                orderCount: bill.orderCount,
                sourceOrders: orders,
                items: orders.flatMap(order => Array.isArray(order.items) ? order.items : [])
            };
        });
    }

    function normalizeArray(value) {

        if (Array.isArray(value)) {
            return value;
        }

        if (Array.isArray(value?.content)) {
            return value.content;
        }

        if (Array.isArray(value?.orders)) {
            return value.orders;
        }

        if (Array.isArray(value?.tables)) {
            return value.tables;
        }

        if (Array.isArray(value?.reservations)) {
            return value.reservations;
        }

        return [];
    }

    function normalizeStatus(value) {
        return String(value || "")
            .trim()
            .toUpperCase();
    }

    function renderMetrics() {

        const unpaidOrders =
            state.orders.filter(function (order) {
                return normalizeStatus(
                    order.paymentStatus
                ) !== "PAID";
            });

        const bookedReservations =
            state.reservations.filter(function (reservation) {
                return normalizeStatus(
                    reservation.status
                ) === "BOOKED";
            });

        elements.unpaidOrderCount.textContent =
            String(unpaidOrders.length);

        elements.reservationCount.textContent =
            String(bookedReservations.length);
    }

    /*
     * Finds one unpaid order for a restaurant table.
     */
    function getOrderForTable(table) {

        return state.orders.find(function (order) {

            const orderIsUnpaid =
                normalizeStatus(
                    order.paymentStatus
                ) !== "PAID";

            const sameTableId =
                order.tableId !== undefined &&
                Number(order.tableId) === Number(table.id);

            const sameTableNumber =
                String(order.tableNumber || "") ===
                String(table.tableNumber || "");

            return orderIsUnpaid &&
                (sameTableId || sameTableNumber);
        });
    }

    function getReservationById(reservationId) {

        return state.reservations.find(
            function (reservation) {
                return Number(reservation.id) ===
                    Number(reservationId);
            }
        );
    }

    function getTableById(tableId) {

        return state.tables.find(
            function (table) {
                return Number(table.id) ===
                    Number(tableId);
            }
        );
    }

    function getBookedReservationsForTable(tableId) {

        return state.reservations
            .filter(function (reservation) {
                return (
                        Number(reservation.tableId) ===
                        Number(tableId)
                    ) &&
                    normalizeStatus(
                        reservation.status
                    ) === "BOOKED";
            })
            .sort(function (first, second) {
                return new Date(first.reservationAt) -
                    new Date(second.reservationAt);
            });
    }

    function getBlockingReservation(tableId) {

        return getBookedReservationsForTable(tableId)
            .find(function (reservation) {

                if (
                    reservation.currentlyBlockingTable === true
                ) {
                    return true;
                }

                return isReservationBlockingNow(
                    reservation
                );
            });
    }

    function getNextReservation(tableId) {

        const now = new Date();

        return getBookedReservationsForTable(tableId)
            .find(function (reservation) {
                const end =
                    getReservationWindowEnd(reservation);

                return end > now;
            });
    }

    function isReservationBlockingNow(reservation) {

        const now = new Date();

        const start =
            getReservationWindowStart(reservation);

        const end =
            getReservationWindowEnd(reservation);

        return now >= start && now < end;
    }

    function getReservationWindowStart(reservation) {

        if (reservation.windowStart) {
            return new Date(reservation.windowStart);
        }

        const reservationDate =
            new Date(reservation.reservationAt);

        return new Date(
            reservationDate.getTime() -
            (30 * 60 * 1000)
        );
    }

    function getReservationWindowEnd(reservation) {

        if (reservation.windowEnd) {
            return new Date(reservation.windowEnd);
        }

        const reservationDate =
            new Date(reservation.reservationAt);

        return new Date(
            reservationDate.getTime() +
            (2 * 60 * 60 * 1000)
        );
    }

    function getEffectiveTableStatus(table) {

        const order =
            getOrderForTable(table);

        if (order) {
            return "OCCUPIED";
        }

        const blockingReservation =
            getBlockingReservation(table.id);

        if (blockingReservation) {
            return "RESERVED";
        }

        const storedStatus =
            normalizeStatus(table.status);

        if (storedStatus === "OCCUPIED") {
            return "OCCUPIED";
        }

        return "AVAILABLE";
    }

    /*
     * Creates the table floor plan.
     */
    function renderFloorPlan() {

        if (state.tables.length === 0) {
            elements.floorGrid.innerHTML = `
                <div class="cashier-empty-state">
                    No restaurant tables were found.
                </div>
            `;

            return;
        }

        elements.floorGrid.innerHTML =
            state.tables.map(function (table) {

                const status =
                    getEffectiveTableStatus(table);

                const statusClass =
                    status.toLowerCase();

                const order =
                    getOrderForTable(table);

                const blockingReservation =
                    getBlockingReservation(table.id);

                const nextReservation =
                    getNextReservation(table.id);

                let bodyHtml = `
                    <p class="guest-identity-label">
                        <em>No active guests</em>
                    </p>
                `;

                let actionHtml = `
                    <button
                        class="card-action-inline-btn"
                        type="button"
                        data-action="create-reservation"
                        data-table-id="${table.id}"
                    >
                        Reserve Table
                    </button>
                `;

                if (status === "RESERVED") {

                    bodyHtml = `
                        <p class="guest-identity-label">
                            Reserved for
                            <strong>
                                ${escapeHtml(
                        blockingReservation.customerName
                    )}
                            </strong>
                        </p>

                        <p class="guest-pax-count">
                            ${blockingReservation.guestCount} guests
                        </p>

                        <span class="reservation-time-label">
                            ${escapeHtml(
                        formatReservationDateTime(
                            blockingReservation.reservationAt
                        )
                    )}
                        </span>
                    `;

                    actionHtml = `
                        <button
                            class="card-action-inline-btn"
                            type="button"
                            data-action="edit-reservation"
                            data-reservation-id="${blockingReservation.id}"
                        >
                            Manage Reservation
                        </button>
                    `;
                }

                if (status === "OCCUPIED") {

                    bodyHtml = `
                        <span class="unpaid-order-badge">
                            ${
                        order
                            ? "Unpaid Order"
                            : "Checked In"
                    }
                        </span>

                        <p class="guest-pax-count">
                            ${
                        order
                            ? `Order #${order.orderId}`
                            : "Waiting for waiter order"
                    }
                        </p>
                    `;

                    actionHtml = order
                        ? `
                            <button
                                class="card-action-inline-btn"
                                type="button"
                                data-action="open-bill"
                                data-table-id="${table.id}"
                            >
                                Open Bill
                            </button>
                        `
                        : `
                            <button
                                class="card-action-inline-btn"
                                type="button"
                                disabled
                            >
                                Waiting for Order
                            </button>
                        `;
                }

                const nextReservationHtml =
                    status === "AVAILABLE" &&
                    nextReservation
                        ? `
                            <div class="table-next-reservation">
                                Next booking:
                                <strong>
                                    ${escapeHtml(
                            nextReservation.customerName
                        )}
                                </strong>

                                <br>

                                ${escapeHtml(
                            formatReservationDateTime(
                                nextReservation.reservationAt
                            )
                        )}
                            </div>
                        `
                        : "";

                return `
                    <article
                        class="table-layout-card status-${statusClass}"
                        data-table-id="${table.id}"
                    >
                        <div>

                            <div class="table-card-top">

                                <h5 class="table-label-id">
                                    ${escapeHtml(
                    table.tableNumber
                )}
                                </h5>

                                <span
                                    class="badge-status-dot status-${statusClass}"
                                >
                                    ${status}
                                </span>

                            </div>

                            <div class="table-card-body">
                                ${bodyHtml}
                                ${nextReservationHtml}
                            </div>

                        </div>

                        <div class="table-card-footer">
                            ${actionHtml}
                        </div>

                    </article>
                `;
            }).join("");
    }

    /*
     * Displays all future and currently active bookings.
     */
    function renderReservationFeed() {

        const visibleReservations =
            state.reservations
                .filter(function (reservation) {

                    if (
                        normalizeStatus(
                            reservation.status
                        ) !== "BOOKED"
                    ) {
                        return false;
                    }

                    return getReservationWindowEnd(
                        reservation
                    ) > new Date();
                })
                .sort(function (first, second) {
                    return new Date(first.reservationAt) -
                        new Date(second.reservationAt);
                });

        if (visibleReservations.length === 0) {

            elements.reservationList.innerHTML = `
                <div class="empty-reservation-state">
                    No active or upcoming reservations.
                </div>
            `;

            return;
        }

        elements.reservationList.innerHTML =
            visibleReservations
                .map(function (reservation) {

                    return `
                        <div class="reservation-list-card">

                            <div class="reservation-card-heading">

                                <span class="reservation-card-table">
                                    ${escapeHtml(
                        reservation.tableNumber
                    )}
                                </span>

                                <span class="reservation-feed-badge">
                                    ${
                        isReservationBlockingNow(
                            reservation
                        )
                            ? "ACTIVE"
                            : "UPCOMING"
                    }
                                </span>

                            </div>

                            <div class="reservation-card-details">

                                <strong>Name:</strong>
                                ${escapeHtml(
                        reservation.customerName
                    )}

                                <br>

                                <strong>Guests:</strong>
                                ${reservation.guestCount}

                                <br>

                                <strong>Phone:</strong>
                                ${escapeHtml(
                        reservation.customerPhone
                    )}

                                <br>

                                <strong>Time:</strong>
                                ${escapeHtml(
                        formatReservationDateTime(
                            reservation.reservationAt
                        )
                    )}

                            </div>

                            <button
                                class="reservation-manage-btn"
                                type="button"
                                data-action="edit-reservation"
                                data-reservation-id="${reservation.id}"
                            >
                                Manage Reservation
                            </button>

                        </div>
                    `;
                })
                .join("");
    }

    /*
     * Opens a blank reservation form.
     */
    function openCreateReservation(tableId) {

        const table =
            getTableById(tableId);

        if (!table) {
            showToast(
                "Restaurant table was not found.",
                "error"
            );

            return;
        }

        state.selectedTableId =
            Number(tableId);

        state.selectedReservationId = null;

        elements.reservationForm.reset();

        elements.reservationIdInput.value = "";

        elements.reservationTableIdInput.value =
            String(tableId);

        elements.reservationGuestInput.value = "1";

        const defaultDate =
            new Date(Date.now() + 60 * 60 * 1000);

        elements.reservationDateInput.value =
            toDateInputValue(defaultDate);

        elements.reservationTimeInput.value =
            toTimeInputValue(defaultDate);

        elements.reservationTitle.textContent =
            `Create Reservation: ${table.tableNumber}`;

        elements.cancelReservationButton.style.display =
            "none";

        elements.checkInReservationButton.style.display =
            "none";

        elements.saveReservationButton.textContent =
            "Save Reservation";

        clearReservationMessage();

        reservationModal.show();

        window.setTimeout(function () {
            elements.reservationNameInput.focus();
        }, 180);
    }

    /*
     * Opens an existing reservation for editing.
     */
    function openEditReservation(reservationId) {

        const reservation =
            getReservationById(reservationId);

        if (!reservation) {
            showToast(
                "Reservation was not found.",
                "error"
            );

            return;
        }

        const reservationDate =
            new Date(reservation.reservationAt);

        state.selectedTableId =
            Number(reservation.tableId);

        state.selectedReservationId =
            Number(reservation.id);

        elements.reservationIdInput.value =
            String(reservation.id);

        elements.reservationTableIdInput.value =
            String(reservation.tableId);

        elements.reservationNameInput.value =
            reservation.customerName || "";

        elements.reservationPhoneInput.value =
            reservation.customerPhone || "";

        elements.reservationGuestInput.value =
            String(reservation.guestCount || 1);

        elements.reservationDateInput.value =
            toDateInputValue(reservationDate);

        elements.reservationTimeInput.value =
            toTimeInputValue(reservationDate);

        elements.reservationTitle.textContent =
            `Edit Reservation: ${reservation.tableNumber}`;

        elements.cancelReservationButton.style.display =
            "inline-block";

        elements.checkInReservationButton.style.display =
            "inline-block";

        elements.saveReservationButton.textContent =
            "Update Reservation";

        clearReservationMessage();

        reservationModal.show();
    }

    /*
     * Saves a new or edited reservation.
     */
    async function saveReservation() {

        clearReservationMessage();

        const tableId =
            Number(
                elements.reservationTableIdInput.value
            );

        const customerName =
            elements.reservationNameInput.value.trim();

        const customerPhone =
            elements.reservationPhoneInput.value.trim();

        const guestCount =
            Number(elements.reservationGuestInput.value);

        const reservationDate =
            elements.reservationDateInput.value;

        const reservationTime =
            elements.reservationTimeInput.value;

        if (!tableId) {
            showReservationError(
                "Please choose a restaurant table."
            );

            return;
        }

        if (!customerName) {
            showReservationError(
                "Please enter the customer name."
            );

            return;
        }

        if (!customerPhone) {
            showReservationError(
                "Please enter the customer phone number."
            );

            return;
        }

        if (
            !Number.isInteger(guestCount) ||
            guestCount < 1 ||
            guestCount > 30
        ) {
            showReservationError(
                "Guest count must be between 1 and 30."
            );

            return;
        }

        if (!reservationDate || !reservationTime) {
            showReservationError(
                "Please enter the reservation date and time."
            );

            return;
        }

        const reservationAt =
            `${reservationDate}T${reservationTime}:00`;

        if (
            new Date(reservationAt).getTime() <=
            Date.now()
        ) {
            showReservationError(
                "Reservation time must be in the future."
            );

            return;
        }

        const requestBody = {
            tableId: tableId,
            customerName: customerName,
            customerPhone: customerPhone,
            guestCount: guestCount,
            reservationAt: reservationAt
        };

        const editing =
            state.selectedReservationId !== null;

        const endpoint = editing
            ? API.reservation(
                state.selectedReservationId
            )
            : API.reservations;

        const method =
            editing ? "PUT" : "POST";

        setReservationButtonsLoading(true);

        try {

            await apiFetch(endpoint, {
                method: method,
                body: JSON.stringify(requestBody)
            });

            reservationModal.hide();

            showToast(
                editing
                    ? "Reservation updated successfully."
                    : "Reservation created successfully.",
                "success"
            );

            await refreshCashierData(false);

        } catch (error) {

            console.error(
                "Reservation save error:",
                error
            );

            showReservationError(error.message);

        } finally {

            setReservationButtonsLoading(false);
        }
    }

    /*
     * Cancels an existing reservation.
     */
    async function cancelReservation() {

        if (state.selectedReservationId === null) {
            return;
        }

        const confirmed = window.confirm(
            "Are you sure you want to cancel this reservation?"
        );

        if (!confirmed) {
            return;
        }

        setReservationButtonsLoading(true);

        try {

            await apiFetch(
                API.cancelReservation(
                    state.selectedReservationId
                ),
                {
                    method: "PUT"
                }
            );

            reservationModal.hide();

            showToast(
                "Reservation cancelled successfully.",
                "success"
            );

            await refreshCashierData(false);

        } catch (error) {

            showReservationError(error.message);

        } finally {

            setReservationButtonsLoading(false);
        }
    }

    /*
     * Checks in a booked customer.
     */
    async function checkInReservation() {

        if (state.selectedReservationId === null) {
            return;
        }

        const confirmed = window.confirm(
            "Check in this customer and mark the table occupied?"
        );

        if (!confirmed) {
            return;
        }

        setReservationButtonsLoading(true);

        try {

            await apiFetch(
                API.checkInReservation(
                    state.selectedReservationId
                ),
                {
                    method: "PUT"
                }
            );

            reservationModal.hide();

            showToast(
                "Customer checked in. Table is now occupied.",
                "success"
            );

            await refreshCashierData(false);

        } catch (error) {

            showReservationError(error.message);

        } finally {

            setReservationButtonsLoading(false);
        }
    }

    /*
     * Opens an unpaid waiter order.
     */
    function openBillingWorkspace(tableId) {

        const table =
            getTableById(tableId);

        if (!table) {
            showToast(
                "Restaurant table was not found.",
                "error"
            );

            return;
        }

        const order =
            getOrderForTable(table);

        if (!order) {
            showToast(
                "This table does not have an unpaid order.",
                "error"
            );

            return;
        }

        state.selectedTableId =
            Number(tableId);

        state.selectedOrderId =
            Number(order.orderId);

        const relatedReservation =
            getMostRelevantReservation(tableId);

        renderBillingData(
            table,
            order,
            relatedReservation
        );

        elements.floorPane.classList.remove(
            "active-workspace"
        );

        elements.billingPane.classList.add(
            "active-workspace"
        );
    }

    function getMostRelevantReservation(tableId) {

        return state.reservations
            .filter(function (reservation) {
                return Number(reservation.tableId) ===
                    Number(tableId);
            })
            .filter(function (reservation) {
                return normalizeStatus(
                    reservation.status
                ) !== "CANCELLED";
            })
            .sort(function (first, second) {
                return new Date(second.reservationAt) -
                    new Date(first.reservationAt);
            })[0] || null;
    }

    /*
     * Displays bill and receipt information.
     */
    function renderBillingData(
        table,
        order,
        reservation
    ) {

        document.getElementById(
            "active-context-table-label"
        ).textContent = table.tableNumber;

        document.getElementById(
            "card-meta-table"
        ).textContent = table.tableNumber;

        document.getElementById(
            "card-meta-order"
        ).textContent = `#${order.orderId}`;

        document.getElementById(
            "card-meta-name"
        ).textContent =
            reservation?.customerName ||
            "Walk-in Guest";

        document.getElementById(
            "card-meta-phone"
        ).textContent =
            reservation?.customerPhone ||
            "--";

        document.getElementById(
            "card-meta-waiter"
        ).textContent =
            order.waiterName ||
            order.waiterUsername ||
            "--";

        const items =
            Array.isArray(order.items)
                ? order.items
                : [];

        const summaryTarget =
            document.getElementById(
                "kot-summary-list-target"
            );

        const receiptTarget =
            document.getElementById(
                "tape-items-target"
            );

        if (items.length === 0) {

            summaryTarget.innerHTML = `
                <div class="cashier-empty-state">
                    No order items found.
                </div>
            `;

            receiptTarget.innerHTML = `
                <div class="receipt-line">
                    <span>NO ITEMS</span>
                    <span>0</span>
                </div>
            `;

        } else {

            summaryTarget.innerHTML =
                items.map(function (item) {

                    const name =
                        item.menuItemName ||
                        item.name ||
                        "Menu Item";

                    const quantity =
                        Number(item.quantity || 0);

                    const lineTotal =
                        getItemTotal(item);

                    return `
                        <div class="order-item-list-row">

                            <div>
                                <span class="item-row-qty">
                                    ${quantity}×
                                </span>

                                ${escapeHtml(name)}
                            </div>

                            <span class="item-row-total-val">
                                ${formatMoney(lineTotal)}
                            </span>

                        </div>
                    `;
                }).join("");

            receiptTarget.innerHTML =
                items.map(function (item) {

                    const name =
                        item.menuItemName ||
                        item.name ||
                        "Menu Item";

                    const quantity =
                        Number(item.quantity || 0);

                    const lineTotal =
                        getItemTotal(item);

                    return `
                        <div class="receipt-line">

                            <span>
                                ${quantity}x
                                ${escapeHtml(name)}
                            </span>

                            <span>
                                ${Number(lineTotal).toLocaleString()}
                            </span>

                        </div>
                    `;
                }).join("");
        }

        const subtotal =
            getOrderSubtotal(order);

        const tax =
            Math.round(subtotal * TAX_RATE);

        const grandTotal =
            subtotal + tax;

        setBillingMoney(
            subtotal,
            tax,
            grandTotal
        );

        document.getElementById(
            "tape-ticket-id"
        ).textContent =
            `#ORDER-${order.orderId}`;

        document.getElementById(
            "tape-datetime"
        ).textContent =
            formatDateTime(new Date());

        document.getElementById(
            "tape-table-id"
        ).textContent =
            table.tableNumber;

        // Reset voucher print requirement whenever a bill workspace is rendered
        resetVoucherPrintState();
    }

    function getItemTotal(item) {

        if (item.subtotal !== undefined) {
            return Number(item.subtotal || 0);
        }

        const price =
            Number(
                item.unitPrice ??
                item.price ??
                0
            );

        const quantity =
            Number(item.quantity || 0);

        return price * quantity;
    }

    function getOrderSubtotal(order) {

        if (
            Array.isArray(order.items) &&
            order.items.length > 0
        ) {
            const itemTotal =
                order.items.reduce(
                    function (sum, item) {
                        return sum + getItemTotal(item);
                    },
                    0
                );

            if (itemTotal > 0) {
                return itemTotal;
            }
        }

        return Number(order.totalAmount || 0);
    }

    function setBillingMoney(
        subtotal,
        tax,
        total
    ) {

        document.getElementById(
            "billing-gross-sub"
        ).textContent = formatMoney(subtotal);

        document.getElementById(
            "billing-tax"
        ).textContent = formatMoney(tax);

        document.getElementById(
            "billing-grand-total"
        ).textContent = formatMoney(total);

        document.getElementById(
            "tape-subtotal"
        ).textContent = formatMoney(subtotal);

        document.getElementById(
            "tape-tax"
        ).textContent = formatMoney(tax);

        document.getElementById(
            "tape-total"
        ).textContent = formatMoney(total);
    }

    function returnToFloorPlan() {

        state.selectedOrderId = null;
        resetVoucherPrintState();

        elements.billingPane.classList.remove(
            "active-workspace"
        );

        elements.floorPane.classList.add(
            "active-workspace"
        );
    }

    /**
     * Triggers native browser print dialog targeting the receipt
     */
    function printReceipt() {
        const receiptElement = document.querySelector(".paper-tape-wrapper") ||
            document.getElementById("paper-tape") ||
            document.querySelector(".receipt-tape-column");

        if (!receiptElement) {
            showToast("Receipt template not found.", "error");
            return;
        }

        if (state.selectedOrderId === null) {
            showToast("No active bill selected to print.", "error");
            return;
        }

        // Mark voucher as printed and update settle payment button state
        isVoucherPrinted = true;
        updateCheckoutButtonState();

        // Launch browser print workflow
        window.print();
    }

    /**
     * Updates checkout/settle payment button state & UI hint
     */
    function updateCheckoutButtonState() {

        if (!elements.checkoutButton) return;

        const hasSelectedOrder = state.selectedOrderId !== null;

        if (!hasSelectedOrder) {
            elements.checkoutButton.disabled = true;
            elements.checkoutButton.title = "No active order selected.";
        } else if (!isVoucherPrinted) {
            elements.checkoutButton.disabled = true;
            elements.checkoutButton.title = "Please print the voucher first to enable payment settlement.";
        } else {
            elements.checkoutButton.disabled = false;
            elements.checkoutButton.title = "Proceed to settle payment.";
        }
    }

    /**
     * Resets the print lock requirement
     */
    function resetVoucherPrintState() {
        isVoucherPrinted = false;
        updateCheckoutButtonState();
    }

    /*
     * Sends payment information to Spring Boot.
     */
    async function finalizePayment(paymentMethod) {

        if (state.selectedOrderId === null) {
            showToast(
                "No order has been selected.",
                "error"
            );

            return;
        }

        elements.cashButton.disabled = true;
        elements.digitalButton.disabled = true;

        try {

            await apiFetch(
                API.payTable(state.selectedOrderId),
                {
                    method: "POST",

                    body: JSON.stringify({
                        paymentMethod: paymentMethod,
                        method: paymentMethod
                    })
                }
            );

            paymentModal.hide();

            showToast(
                "Payment completed successfully.",
                "success"
            );

            returnToFloorPlan();

            await refreshCashierData(false);

        } catch (error) {

            showToast(error.message, "error");

        } finally {

            elements.cashButton.disabled = false;
            elements.digitalButton.disabled = false;
        }
    }

    function showReservationError(message) {
        elements.reservationMessage.textContent =
            message;
    }

    function clearReservationMessage() {
        elements.reservationMessage.textContent = "";
    }

    function setReservationButtonsLoading(loading) {

        elements.saveReservationButton.disabled =
            loading;

        elements.cancelReservationButton.disabled =
            loading;

        elements.checkInReservationButton.disabled =
            loading;
    }

    function setConnectionStatus(
        status,
        message
    ) {

        elements.connectionDot.className =
            `cashier-connection-dot ${status}`;

        elements.connectionText.textContent =
            message;
    }

    function showToast(message, type) {

        window.clearTimeout(toastTimer);

        elements.toast.textContent = message;

        elements.toast.className =
            type
                ? `cashier-toast show ${type}`
                : "cashier-toast show";

        toastTimer = window.setTimeout(
            function () {
                elements.toast.className =
                    "cashier-toast";
            },
            3500
        );
    }

    function setMinimumReservationDate() {

        elements.reservationDateInput.min =
            toDateInputValue(new Date());
    }

    function toDateInputValue(date) {

        const year =
            date.getFullYear();

        const month =
            String(date.getMonth() + 1)
                .padStart(2, "0");

        const day =
            String(date.getDate())
                .padStart(2, "0");

        return `${year}-${month}-${day}`;
    }

    function toTimeInputValue(date) {

        const hours =
            String(date.getHours())
                .padStart(2, "0");

        const minutes =
            String(date.getMinutes())
                .padStart(2, "0");

        return `${hours}:${minutes}`;
    }

    function formatReservationDateTime(value) {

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

    function formatDateTime(date) {

        return new Intl.DateTimeFormat(
            "en-GB",
            {
                day: "2-digit",
                month: "2-digit",
                year: "numeric",
                hour: "2-digit",
                minute: "2-digit"
            }
        ).format(date);
    }

    function formatMoney(value) {

        return `${Number(value || 0)
            .toLocaleString("en-US")} MMK`;
    }

    function escapeHtml(value) {

        return String(value ?? "")
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll('"', "&quot;")
            .replaceAll("'", "&#039;");
    }

    /*
     * Static and dynamic click actions.
     */
    function bindStaticEvents() {

        elements.refreshButton.addEventListener(
            "click",
            function () {
                refreshCashierData(true);
            }
        );

        elements.floorGrid.addEventListener(
            "click",
            function (event) {

                const button =
                    event.target.closest(
                        "[data-action]"
                    );

                if (!button) {
                    return;
                }

                const action =
                    button.dataset.action;

                if (action === "create-reservation") {
                    openCreateReservation(
                        Number(button.dataset.tableId)
                    );
                }

                if (action === "edit-reservation") {
                    openEditReservation(
                        Number(
                            button.dataset.reservationId
                        )
                    );
                }

                if (action === "open-bill") {
                    openBillingWorkspace(
                        Number(button.dataset.tableId)
                    );
                }
            }
        );

        elements.reservationList.addEventListener(
            "click",
            function (event) {

                const button =
                    event.target.closest(
                        "[data-action='edit-reservation']"
                    );

                if (!button) {
                    return;
                }

                openEditReservation(
                    Number(button.dataset.reservationId)
                );
            }
        );

        elements.saveReservationButton.addEventListener(
            "click",
            saveReservation
        );

        elements.cancelReservationButton.addEventListener(
            "click",
            cancelReservation
        );

        elements.checkInReservationButton.addEventListener(
            "click",
            checkInReservation
        );

        elements.reservationForm.addEventListener(
            "submit",
            function (event) {
                event.preventDefault();
                saveReservation();
            }
        );

        elements.reservationForm
            .querySelectorAll("input")
            .forEach(function (input) {

                input.addEventListener(
                    "input",
                    clearReservationMessage
                );
            });

        elements.backButton.addEventListener(
            "click",
            returnToFloorPlan
        );

        // Bind print trigger to print button element if available
        if (elements.printButton) {
            elements.printButton.addEventListener(
                "click",
                printReceipt
            );
        } else {
            // Alternative delegate click binding for print button
            document.addEventListener("click", function(event) {
                if (event.target.closest("#print-receipt-btn")) {
                    printReceipt();
                }
            });
        }

        elements.checkoutButton.addEventListener(
            "click",
            function () {
                if (state.selectedOrderId !== null && isVoucherPrinted) {
                    paymentModal.show();
                }
            }
        );

        elements.cashButton.addEventListener(
            "click",
            function () {
                finalizePayment(
                    PAYMENT_METHOD.CASH
                );
            }
        );

        elements.digitalButton.addEventListener(
            "click",
            function () {
                finalizePayment(
                    PAYMENT_METHOD.DIGITAL
                );
            }
        );

        elements.profileButton.addEventListener(
            "click",
            function (event) {

                event.stopPropagation();

                const opening =
                    !elements.profileDropdown
                        .classList
                        .contains("show");

                elements.profileDropdown
                    .classList
                    .toggle("show", opening);

                elements.profileButton
                    .setAttribute(
                        "aria-expanded",
                        String(opening)
                    );
            }
        );

        elements.profileDropdown.addEventListener(
            "click",
            function (event) {
                event.stopPropagation();
            }
        );

        document.addEventListener(
            "click",
            function () {

                elements.profileDropdown
                    .classList
                    .remove("show");

                elements.profileButton
                    .setAttribute(
                        "aria-expanded",
                        "false"
                    );
            }
        );

        elements.logoutButton.addEventListener(
            "click",
            logout
        );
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
});