// Utility to keep pages automatically synchronized without manual page reloads.
// Reacts to real-time WebSocket events (dispatched by navbar.js), tab visibility/focus,
// bfcache pageshow, and a lightweight fallback interval while the tab is visible.

export function registerLiveSync(refreshFn, options = {}) {
    const {
        intervalMs = 15000,
        debounceMs = 250,
        onNotification = true,
        onMessage = false,
        onResync = true
    } = options;

    let isRunning = false;
    let pending = false;
    let debounceTimer = null;
    let intervalTimer = null;

    async function executeRefresh() {
        if (isRunning) {
            pending = true;
            return;
        }
        isRunning = true;
        try {
            await refreshFn();
        } catch (err) {
            // Silent background refresh should never disrupt visible UI
        } finally {
            isRunning = false;
            if (pending) {
                pending = false;
                schedule(200);
            }
        }
    }

    function schedule(delay = debounceMs) {
        if (debounceTimer) clearTimeout(debounceTimer);
        debounceTimer = setTimeout(() => {
            debounceTimer = null;
            executeRefresh();
        }, delay);
    }

    const handleNotif = () => schedule(debounceMs);
    const handleMsg = () => schedule(debounceMs);
    const handleResync = () => schedule(debounceMs);
    const handleVisibility = () => {
        if (document.visibilityState === "visible") {
            schedule(100);
        }
    };
    const handleFocus = () => schedule(150);
    const handlePageShow = (e) => {
        if (e.persisted) schedule(50);
    };

    if (onNotification) window.addEventListener("edunetwork:notification", handleNotif);
    if (onMessage) window.addEventListener("edunetwork:message", handleMsg);
    if (onResync) window.addEventListener("edunetwork:ws-resync", handleResync);

    document.addEventListener("visibilitychange", handleVisibility);
    window.addEventListener("focus", handleFocus);
    window.addEventListener("pageshow", handlePageShow);

    if (intervalMs > 0) {
        intervalTimer = setInterval(() => {
            if (document.visibilityState === "visible") {
                executeRefresh();
            }
        }, intervalMs);
    }

    const cleanup = () => {
        if (debounceTimer) clearTimeout(debounceTimer);
        if (intervalTimer) clearInterval(intervalTimer);
        if (onNotification) window.removeEventListener("edunetwork:notification", handleNotif);
        if (onMessage) window.removeEventListener("edunetwork:message", handleMsg);
        if (onResync) window.removeEventListener("edunetwork:ws-resync", handleResync);
        document.removeEventListener("visibilitychange", handleVisibility);
        window.removeEventListener("focus", handleFocus);
        window.removeEventListener("pageshow", handlePageShow);
    };

    window.addEventListener("beforeunload", cleanup);
    return { trigger: () => schedule(0), cleanup };
}
