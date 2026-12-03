import { getCurrentUserCached, logout } from "../api/auth.js";
import { httpClient, getAccessToken, setAccessToken } from "../api/client.js";
import { StompClient } from "../ws/stomp-client.js";
import { icon } from "../utils/icons.js";
import { formatDateTime } from "../utils/date.js";
import { showModal } from "./modal.js";
import { showToast } from "../utils/toast.js";

const SIDEBAR_COLLAPSE_KEY = "edunetwork_sidebar_collapsed";
let globalNotifStomp = null;

function getInitials(name) {
    if (!name) return "U";
    const parts = name.trim().split(/\s+/);
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

function escapeHtml(str) {
    if (!str) return "";
    return String(str).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

function getNavItems(user) {
    const isAdmin = user.role === "ADMIN";
    if (isAdmin) {
        return [
            {
                group: "Chức năng chính",
                items: [
                    { id: "admin", label: "Quản trị hệ thống", href: "/pages/admin.html", icon: "shield" }
                ]
            }
        ];
    }

    const isTeacher = user.role === "TEACHER";
    const mainItems = [
        { id: "dashboard", label: "Bảng điều khiển", href: "/pages/dashboard.html", icon: "dashboard" },
        { id: "classes", label: "Lớp học của tôi", href: "/pages/classes.html", icon: "classes" }
    ];

    if (!isTeacher) {
        mainItems.push({ id: "join", label: "Tham gia lớp", href: "/pages/join.html", icon: "join" });
    }

    return [
        { group: "Chức năng chính", items: mainItems }
    ];
}

export function renderNavbar(activePage = "", options = {}) {
    const navbarElem = document.getElementById("app-navbar");
    if (!navbarElem) return;

    const user = getCurrentUserCached();

    // Public navbar (unauthenticated)
    if (!user) {
        navbarElem.innerHTML = `
            <header class="public-navbar">
                <a class="sidebar-brand" href="/index.html">
                    <span class="brand-mark">${icon("logo")}</span>
                    <span>EDUNETWORK</span>
                </a>
                <nav style="display: flex; align-items: center; gap: 0.65rem;">
                    <a class="btn btn-ghost btn-sm" href="/pages/login.html">Đăng nhập</a>
                    <a class="btn btn-primary btn-sm" href="/pages/register.html">Đăng ký</a>
                </nav>
            </header>
        `;
        return;
    }

    const roleLabel = user.role === "ADMIN" ? "Quản trị viên" : (user.role === "TEACHER" ? "Giáo viên" : "Học sinh");
    const homeHref = user.role === "ADMIN" ? "/pages/admin.html" : "/pages/dashboard.html";
    const initials = getInitials(user.fullName);
    const navGroups = getNavItems(user);

    const breadcrumbs = options.breadcrumbs || [
        { label: "Edunetwork", href: homeHref },
        { label: options.pageTitle || getDefaultPageTitle(activePage) }
    ];

    const breadcrumbHtml = breadcrumbs.map((crumb, idx) => {
        const isLast = idx === breadcrumbs.length - 1;
        if (isLast || !crumb.href) {
            return `<span class="crumb-current">${escapeHtml(crumb.label)}</span>`;
        }
        return `<a href="${crumb.href}">${escapeHtml(crumb.label)}</a><span aria-hidden="true">/</span>`;
    }).join("");

    // Check if shell is already mounted
    let shell = document.getElementById("app-shell");
    if (shell) {
        // Update dynamic parts (user name, active link, breadcrumbs)
        const nameEl = shell.querySelector(".user-menu-name");
        if (nameEl) nameEl.textContent = user.fullName;
        const avatarEls = shell.querySelectorAll(".js-user-avatar");
        avatarEls.forEach(el => { el.textContent = initials; });
        const sidebarName = shell.querySelector(".js-sidebar-user-name");
        if (sidebarName) sidebarName.textContent = user.fullName;
        const bcEl = shell.querySelector(".breadcrumbs");
        if (bcEl) bcEl.innerHTML = breadcrumbHtml;
        shell.querySelectorAll(".sidebar-link").forEach(link => {
            link.classList.toggle("active", link.dataset.navId === activePage);
        });
        return;
    }

    const isCollapsed = sessionStorage.getItem(SIDEBAR_COLLAPSE_KEY) === "1";

    shell = document.createElement("div");
    shell.id = "app-shell";
    shell.className = `app-shell${isCollapsed ? " sidebar-collapsed" : ""}`;

    const navHtml = navGroups.map(group => `
        <div class="sidebar-group-label">${group.group}</div>
        ${group.items.map(item => `
            <a class="sidebar-link ${activePage === item.id ? "active" : ""}" data-nav-id="${item.id}" href="${item.href}" title="${escapeHtml(item.label)}">
                ${icon(item.icon)}
                <span class="sidebar-link-label">${escapeHtml(item.label)}</span>
            </a>
        `).join("")}
    `).join("");

    shell.innerHTML = `
        <div class="sidebar-backdrop" id="sidebar-backdrop"></div>
        <aside class="app-sidebar" aria-label="Điều hướng chính">
            <div class="sidebar-header">
                <a class="sidebar-brand" href="${homeHref}">
                    <span class="brand-mark">${icon("logo")}</span>
                    <span class="brand-text">EDUNETWORK</span>
                </a>
                <button type="button" id="btn-collapse-sidebar" class="btn-icon sidebar-collapse-btn" aria-label="Thu gọn thanh bên" title="Thu gọn thanh bên">
                    ${icon("chevronLeft")}
                </button>
            </div>
            <nav class="sidebar-nav">
                ${navHtml}
            </nav>
            <div class="sidebar-footer">
                <div style="display: flex; align-items: center; gap: 0.65rem; padding: 0.35rem 0.5rem;">
                    <span class="avatar js-user-avatar">${escapeHtml(initials)}</span>
                    <div class="sidebar-user-meta" style="min-width: 0; flex: 1;">
                        <div class="js-sidebar-user-name" style="font-weight: 600; font-size: 0.85rem; color: var(--text-main); overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">${escapeHtml(user.fullName)}</div>
                        <div style="font-size: 0.75rem; color: var(--text-muted);">${roleLabel}</div>
                    </div>
                </div>
            </div>
        </aside>
        <div class="app-main-wrap" id="app-main-wrap">
            <header class="app-topbar">
                <div class="topbar-left">
                    <button type="button" id="btn-mobile-menu" class="btn-icon mobile-menu-btn" aria-label="Mở menu điều hướng">
                        ${icon("menu")}
                    </button>
                    <button type="button" id="btn-expand-sidebar" class="btn-icon desktop-expand-btn" aria-label="Mở rộng thanh bên" title="Mở rộng thanh bên">
                        ${icon("chevronRight")}
                    </button>
                    <nav class="breadcrumbs" aria-label="Breadcrumb">
                        ${breadcrumbHtml}
                    </nav>
                </div>
                <div class="topbar-right">
                    <div class="topbar-popover-wrap">
                        <button type="button" id="btn-topbar-notif" class="btn-icon" aria-label="Thông báo" aria-expanded="false">
                            ${icon("bell")}
                            <span class="notif-dot" id="topbar-notif-dot"></span>
                        </button>
                        <div class="popover-panel" id="topbar-notif-popover" role="region" aria-label="Thông báo gần đây">
                            <div class="popover-header">
                                <span>Thông báo</span>
                                <button type="button" id="btn-popover-read-all" class="btn btn-ghost btn-sm">Đọc tất cả</button>
                            </div>
                            <div class="popover-body" id="topbar-notif-list">
                                <div style="padding: 1.5rem; text-align: center; color: var(--text-muted); font-size: 0.85rem;">Đang tải...</div>
                            </div>
                        </div>
                    </div>

                    <div class="topbar-popover-wrap">
                        <button type="button" id="btn-user-menu" class="user-menu-btn" aria-expanded="false">
                            <span class="avatar avatar-sm js-user-avatar">${escapeHtml(initials)}</span>
                            <span class="user-menu-name">${escapeHtml(user.fullName)}</span>
                            ${icon("chevronDown")}
                        </button>
                        <div class="dropdown-menu" id="user-dropdown-menu" role="menu">
                            <div style="padding: 0.5rem 0.75rem;">
                                <div style="font-weight: 700; font-size: 0.85rem; color: var(--text-main);">${escapeHtml(user.fullName)}</div>
                                <div style="font-size: 0.75rem; color: var(--text-muted);">${escapeHtml(user.email || "")}</div>
                            </div>
                            <div class="dropdown-divider"></div>
                            <a href="/pages/profile.html" class="dropdown-item" role="menuitem">
                                ${icon("profile")}
                                <span>Hồ sơ cá nhân</span>
                            </a>
                            <button type="button" id="btn-logout" class="dropdown-item danger" role="menuitem">
                                ${icon("logout")}
                                <span>Đăng xuất</span>
                            </button>
                        </div>
                    </div>
                </div>
            </header>
        </div>
    `;

    // Move existing <main> inside app-main-wrap
    const existingMain = document.querySelector("main");
    navbarElem.replaceWith(shell);
    const mainWrap = document.getElementById("app-main-wrap");
    if (existingMain) {
        existingMain.classList.remove("container");
        existingMain.classList.add("app-content");
        mainWrap.appendChild(existingMain);
    }

    setupShellInteractions(shell);
    loadTopbarNotifications();
    setupGlobalRealtimeNotifications();
}

function setupGlobalRealtimeNotifications() {
    if (globalNotifStomp) return;

    globalNotifStomp = new StompClient();
    globalNotifStomp.onResync(() => {
        loadTopbarNotifications();
        window.dispatchEvent(new CustomEvent("edunetwork:ws-resync"));
    });
    globalNotifStomp.connect();

    globalNotifStomp.subscribe("/user/queue/notifications", (notification) => {
        if (notification?.title) {
            showToast(`Thông báo mới: ${notification.title}`, "info");
        }
        const dotEl = document.getElementById("topbar-notif-dot");
        if (dotEl) dotEl.classList.add("visible");

        const notifPopover = document.getElementById("topbar-notif-popover");
        if (notifPopover?.classList.contains("open")) {
            loadTopbarNotifications();
        }

        window.dispatchEvent(new CustomEvent("edunetwork:notification", { detail: notification }));
    });

    globalNotifStomp.subscribe("/user/queue/messages", (message) => {
        const isChatPage = window.location.pathname.endsWith("/chat.html");
        if (!isChatPage && message?.senderName) {
            showToast(`Tin nhắn mới từ ${message.senderName}`, "info");
        }
        window.dispatchEvent(new CustomEvent("edunetwork:message", { detail: message }));
    });

    globalNotifStomp.subscribe("/topic/presence", (presence) => {
        if (presence && presence.userId !== undefined) {
            window.dispatchEvent(new CustomEvent("edunetwork:presence", { detail: presence }));
        }
    });

    globalNotifStomp.subscribe("/user/queue/session", (event) => {
        if (event && event.type === "FORCE_LOGOUT") {
            const currentSid = parseJwtSid(getAccessToken());
            if (!currentSid || event.newSessionId !== currentSid) {
                globalNotifStomp?.disconnect();
                setAccessToken(null);
                sessionStorage.removeItem("edunetwork_user_cache");
                window.location.href = "/pages/login.html?reason=session_replaced";
            }
        }
    });

    document.addEventListener("visibilitychange", () => {
        if (document.visibilityState === "visible") {
            loadTopbarNotifications();
        }
    });

    const disconnectGlobalStomp = () => {
        globalNotifStomp?.disconnect();
    };
    window.addEventListener("beforeunload", disconnectGlobalStomp);
    window.addEventListener("pagehide", disconnectGlobalStomp);
    window.addEventListener("edunetwork:logout", disconnectGlobalStomp);
}

function parseJwtSid(token) {
    if (!token) return null;
    try {
        const parts = token.split(".");
        if (parts.length < 2) return null;
        const payload = JSON.parse(atob(parts[1].replace(/-/g, "+").replace(/_/g, "/")));
        return payload.sid || null;
    } catch (e) {
        return null;
    }
}

function getDefaultPageTitle(activePage) {
    const map = {
        dashboard: "Bảng điều khiển",
        classes: "Lớp học của tôi",
        join: "Tham gia lớp học",
        admin: "Quản trị hệ thống",
        assignments: "Bài tập",
        exams: "Kỳ thi",
        grading: "Chấm điểm",
        statistics: "Thống kê kết quả",
        messages: "Tin nhắn",
        notifications: "Thông báo",
        profile: "Hồ sơ cá nhân"
    };
    return map[activePage] || "Trang chủ";
}

function setupShellInteractions(shell) {
    const btnCollapse = document.getElementById("btn-collapse-sidebar");
    const btnExpand = document.getElementById("btn-expand-sidebar");
    const btnMobile = document.getElementById("btn-mobile-menu");
    const backdrop = document.getElementById("sidebar-backdrop");

    if (btnCollapse) {
        btnCollapse.addEventListener("click", () => {
            shell.classList.add("sidebar-collapsed");
            sessionStorage.setItem(SIDEBAR_COLLAPSE_KEY, "1");
        });
    }

    if (btnExpand) {
        btnExpand.addEventListener("click", () => {
            shell.classList.remove("sidebar-collapsed");
            sessionStorage.setItem(SIDEBAR_COLLAPSE_KEY, "0");
        });
    }

    if (btnMobile) {
        btnMobile.addEventListener("click", () => {
            shell.classList.toggle("mobile-nav-open");
        });
    }

    if (backdrop) {
        backdrop.addEventListener("click", () => {
            shell.classList.remove("mobile-nav-open");
        });
    }

    // Popovers
    const btnNotif = document.getElementById("btn-topbar-notif");
    const notifPopover = document.getElementById("topbar-notif-popover");
    const btnUser = document.getElementById("btn-user-menu");
    const userMenu = document.getElementById("user-dropdown-menu");

    if (btnNotif && notifPopover) {
        btnNotif.addEventListener("click", (e) => {
            e.stopPropagation();
            const willOpen = !notifPopover.classList.contains("open");
            userMenu?.classList.remove("open");
            notifPopover.classList.toggle("open", willOpen);
            btnNotif.setAttribute("aria-expanded", String(willOpen));
            if (willOpen) loadTopbarNotifications();
        });
    }

    if (btnUser && userMenu) {
        btnUser.addEventListener("click", (e) => {
            e.stopPropagation();
            const willOpen = !userMenu.classList.contains("open");
            notifPopover?.classList.remove("open");
            userMenu.classList.toggle("open", willOpen);
            btnUser.setAttribute("aria-expanded", String(willOpen));
        });
    }

    document.addEventListener("click", (e) => {
        if (notifPopover && !notifPopover.contains(e.target) && e.target !== btnNotif) {
            notifPopover.classList.remove("open");
            btnNotif?.setAttribute("aria-expanded", "false");
        }
        if (userMenu && !userMenu.contains(e.target) && e.target !== btnUser) {
            userMenu.classList.remove("open");
            btnUser?.setAttribute("aria-expanded", "false");
        }
    });

    const btnReadAll = document.getElementById("btn-popover-read-all");
    if (btnReadAll) {
        btnReadAll.addEventListener("click", async () => {
            try {
                await httpClient("/api/users/notifications/read-all", { method: "POST" });
                showToast("Đã đánh dấu đọc tất cả thông báo", "success");
                loadTopbarNotifications();
            } catch (err) {
                showToast(err.message, "error");
            }
        });
    }

    const btnLogout = document.getElementById("btn-logout");
    if (btnLogout) {
        btnLogout.addEventListener("click", () => {
            userMenu?.classList.remove("open");
            showModal({
                title: "Đăng xuất khỏi hệ thống",
                body: "Bạn có chắc chắn muốn kết thúc phiên làm việc hiện tại?",
                confirmText: "Đăng xuất",
                cancelText: "Ở lại",
                variant: "danger",
                onConfirm: () => logout()
            });
        });
    }
}

async function loadTopbarNotifications() {
    const listEl = document.getElementById("topbar-notif-list");
    const dotEl = document.getElementById("topbar-notif-dot");
    if (!listEl) return;

    try {
        const notifications = await httpClient("/api/users/notifications?page=0&size=8");
        const isNotifRead = (n) => Boolean(n.isRead ?? n.read);
        const hasUnread = Array.isArray(notifications) && notifications.some(n => !isNotifRead(n));
        if (dotEl) dotEl.classList.toggle("visible", hasUnread);

        if (!notifications || notifications.length === 0) {
            listEl.innerHTML = `<div style="padding: 1.5rem; text-align: center; color: var(--text-muted); font-size: 0.85rem;">Chưa có thông báo nào.</div>`;
            return;
        }

        listEl.innerHTML = notifications.map(n => {
            const read = isNotifRead(n);
            return `
            <div class="topbar-notif-item js-topbar-notif-item" data-notif-id="${n.id}" style="padding: 0.75rem 1rem; border-bottom: 1px solid var(--border); background: ${read ? "#FFFFFF" : "var(--primary-light)"}; cursor: pointer; transition: background 0.15s ease;">
                <div style="display: flex; justify-content: space-between; gap: 0.5rem; align-items: baseline;">
                    <strong style="font-size: 0.85rem; color: var(--text-main);">${escapeHtml(n.title)}</strong>
                    <span style="font-size: 0.725rem; color: var(--text-muted); white-space: nowrap;">${formatDateTime(n.createdAt)}</span>
                </div>
                <p style="font-size: 0.8rem; color: var(--text-secondary); margin-top: 0.25rem; line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;">${escapeHtml(n.content)}</p>
            </div>
        `;
        }).join("");

        listEl.querySelectorAll(".js-topbar-notif-item").forEach(item => {
            item.addEventListener("click", async () => {
                const id = item.dataset.notifId;
                const notif = notifications.find(n => String(n.id) === String(id));
                if (!notif) return;

                // Mark as read
                if (!isNotifRead(notif)) {
                    item.style.background = "#FFFFFF";
                    notif.isRead = true;
                    notif.read = true;
                    try {
                        await httpClient(`/api/users/notifications/${id}/read`, { method: "POST" });
                    } catch (err) {
                        console.error("Failed to mark notification as read", err);
                    }
                }

                // Close popover
                const notifPopover = document.getElementById("topbar-notif-popover");
                notifPopover?.classList.remove("open");
                document.getElementById("btn-topbar-notif")?.setAttribute("aria-expanded", "false");

                // Refresh badge & list
                loadTopbarNotifications();

                // Open modal popup showing full notification and action button
                showModal({
                    title: notif.title,
                    bodyHtml: `
                        <div style="line-height: 1.6;">
                            <p style="font-size: 0.95rem; color: var(--text-main); margin-bottom: 0.75rem; white-space: pre-wrap;">${escapeHtml(notif.content)}</p>
                            <div style="font-size: 0.75rem; color: var(--text-muted); display: flex; align-items: center; gap: 0.35rem;">
                                ${icon("clock")}
                                <span>${formatDateTime(notif.createdAt)}</span>
                            </div>
                        </div>
                    `,
                    confirmText: notif.link ? "Đi tới chi tiết" : "Đã hiểu",
                    cancelText: notif.link ? "Đóng" : null,
                    onConfirm: () => {
                        if (notif.link) {
                            window.location.href = notif.link;
                        }
                    }
                });
            });
        });
    } catch (e) {
        listEl.innerHTML = `<div style="padding: 1rem; text-align: center; color: var(--text-muted); font-size: 0.825rem;">Không thể tải thông báo.</div>`;
    }
}
