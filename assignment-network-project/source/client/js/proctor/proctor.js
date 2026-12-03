import { reportViolation } from "../api/exam.js";

// MODULE GIÁM SÁT PHÒNG THI TRỰC TUYẾN (PROCTORING SYSTEM)
// Phát hiện và xử lý vi phạm toàn diện qua Web APIs
// TUYỆT ĐỐI KHÔNG DÙNG EMOJI VÀ ICON

export class ProctorManager {
    constructor(examId, maxViolations, onViolationReported, onAutoSubmitTriggered, onFullscreenStatusChange = null) {
        this.examId = examId;
        this.maxViolations = maxViolations;
        this.currentViolations = 0;
        this.onViolationReported = onViolationReported;
        this.onAutoSubmitTriggered = onAutoSubmitTriggered;
        this.onFullscreenStatusChange = onFullscreenStatusChange;

        this.isActive = false;
        this.lastViolationTimestamp = 0;
        this.debounceThresholdMs = 2000; // Tránh tính 1 hành vi Alt-Tab thành nhiều lần vi phạm
        this.screenCheckInterval = null;

        this.bindEvents();
    }

    bindEvents() {
        this.handleFullscreenChange = this.handleFullscreenChange.bind(this);
        this.handleVisibilityChange = this.handleVisibilityChange.bind(this);
        this.handleWindowBlur = this.handleWindowBlur.bind(this);
        this.handleKeyDown = this.handleKeyDown.bind(this);
        this.handleContextMenu = this.handleContextMenu.bind(this);
        this.handleClipboard = this.handleClipboard.bind(this);
        this.handleDragDrop = this.handleDragDrop.bind(this);
    }

    async enterFullscreen() {
        try {
            const elem = document.documentElement;
            if (elem.requestFullscreen) {
                await elem.requestFullscreen();
            } else if (elem.webkitRequestFullscreen) {
                await elem.webkitRequestFullscreen();
            } else if (elem.msRequestFullscreen) {
                await elem.msRequestFullscreen();
            }
        } catch (err) {
            console.warn("Không thể bật toàn màn hình:", err.message);
        }
    }

    async startMonitoring() {
        this.isActive = true;

        // 1. Giám sát Fullscreen
        document.addEventListener("fullscreenchange", this.handleFullscreenChange);
        document.addEventListener("webkitfullscreenchange", this.handleFullscreenChange);

        // 2. Giám sát chuyển Tab hoặc thu nhỏ cửa sổ
        document.addEventListener("visibilitychange", this.handleVisibilityChange);

        // 3. Giám sát mất focus cửa sổ (chuyển app khác, thông báo ứng dụng khác đè lên)
        window.addEventListener("blur", this.handleWindowBlur);

        // 4. Chặn và giám sát phím tắt nghi vấn (F12, Ctrl+C, Ctrl+V, PrintScreen, Ctrl+Shift+I)
        window.addEventListener("keydown", this.handleKeyDown, true);

        // 5. Chặn chuột phải
        window.addEventListener("contextmenu", this.handleContextMenu);

        // 6. Chặn Copy / Cut / Paste
        window.addEventListener("copy", this.handleClipboard);
        window.addEventListener("cut", this.handleClipboard);
        window.addEventListener("paste", this.handleClipboard);

        // 7. Chặn kéo thả
        window.addEventListener("dragstart", this.handleDragDrop);

        // 8. Kiểm tra nhiều màn hình
        this.checkMultipleScreens();
        this.screenCheckInterval = setInterval(() => {
            if (this.isActive) {
                this.checkMultipleScreens();
            }
        }, 5000);
    }

    stopMonitoring() {
        this.isActive = false;

        document.removeEventListener("fullscreenchange", this.handleFullscreenChange);
        document.removeEventListener("webkitfullscreenchange", this.handleFullscreenChange);
        document.removeEventListener("visibilitychange", this.handleVisibilityChange);
        window.removeEventListener("blur", this.handleWindowBlur);
        window.removeEventListener("keydown", this.handleKeyDown, true);
        window.removeEventListener("contextmenu", this.handleContextMenu);
        window.removeEventListener("copy", this.handleClipboard);
        window.removeEventListener("cut", this.handleClipboard);
        window.removeEventListener("paste", this.handleClipboard);
        window.removeEventListener("dragstart", this.handleDragDrop);

        if (this.screenCheckInterval) {
            clearInterval(this.screenCheckInterval);
            this.screenCheckInterval = null;
        }

        if (document.fullscreenElement) {
            try {
                document.exitFullscreen();
            } catch (e) {}
        }
    }

    handleFullscreenChange() {
        if (!this.isActive) return;
        const isFullscreen = Boolean(document.fullscreenElement || document.webkitFullscreenElement);
        if (this.onFullscreenStatusChange) {
            this.onFullscreenStatusChange(isFullscreen);
        }
        if (!isFullscreen) {
            this.triggerViolation(
                "FULLSCREEN_EXIT",
                "Thí sinh đã thoát chế độ toàn màn hình trong lúc làm bài"
            );
        }
    }

    handleVisibilityChange() {
        if (!this.isActive) return;
        if (document.hidden) {
            this.triggerViolation(
                "TAB_SWITCH",
                "Thí sinh đã chuyển tab trình duyệt hoặc thu nhỏ cửa sổ"
            );
        }
    }

    handleWindowBlur() {
        if (!this.isActive) return;
        // Chỉ tính khi tab vẫn còn visible để tránh double count với visibilitychange
        if (!document.hidden) {
            this.triggerViolation(
                "WINDOW_BLUR",
                "Cửa sổ thi bị mất tiêu điểm (chuyển sang ứng dụng khác hoặc có thông báo che khuất)"
            );
        }
    }

    handleKeyDown(e) {
        if (!this.isActive) return;

        const isCtrl = e.ctrlKey || e.metaKey;
        const isShift = e.shiftKey;
        const key = e.key.toUpperCase();

        // Chặn F12 (DevTools)
        if (e.key === "F12") {
            e.preventDefault();
            this.triggerViolation("KEYBOARD_SHORTCUT", "Nhấn phím F12 (mở công cụ phát triển)");
            return;
        }

        // Chặn PrintScreen
        if (e.key === "PrintScreen") {
            e.preventDefault();
            this.triggerViolation("KEYBOARD_SHORTCUT", "Nhấn phím chụp màn hình (PrintScreen)");
            return;
        }

        // Chặn Ctrl+Shift+I, Ctrl+Shift+J, Ctrl+Shift+C (DevTools)
        if (isCtrl && isShift && (key === "I" || key === "J" || key === "C")) {
            e.preventDefault();
            this.triggerViolation("KEYBOARD_SHORTCUT", `Tổ hợp phím Ctrl+Shift+${key} mở công cụ phát triển`);
            return;
        }

        // Chặn Ctrl+C, Ctrl+V, Ctrl+X, Ctrl+U (Xem mã nguồn), Ctrl+S (Lưu trang)
        if (isCtrl && (key === "C" || key === "V" || key === "X" || key === "U" || key === "S")) {
            e.preventDefault();
            this.triggerViolation("KEYBOARD_SHORTCUT", `Tổ hợp phím Ctrl+${key} bị cấm trong phòng thi`);
            return;
        }
    }

    handleContextMenu(e) {
        if (!this.isActive) return;
        e.preventDefault();
        this.triggerViolation("CONTEXT_MENU", "Nhấn chuột phải trong phòng thi");
    }

    handleClipboard(e) {
        if (!this.isActive) return;
        e.preventDefault();
        this.triggerViolation("CLIPBOARD_ACTION", "Có hành vi sao chép hoặc dán dữ liệu");
    }

    handleDragDrop(e) {
        if (!this.isActive) return;
        e.preventDefault();
    }

    async checkMultipleScreens() {
        if (!this.isActive) return;

        // Kiểm tra thuộc tính screen.isExtended
        if (window.screen && window.screen.isExtended) {
            this.triggerViolation("MULTIPLE_SCREENS", "Phát hiện thí sinh đang sử dụng nhiều hơn một màn hình");
        }

        // Kiểm tra Window Management API nếu được cấp quyền
        if ("getScreenDetails" in window && navigator.permissions) {
            try {
                const permission = await navigator.permissions.query({ name: "window-management" });
                if (permission.state === "granted") {
                    const details = await window.getScreenDetails();
                    if (details.screens && details.screens.length > 1) {
                        this.triggerViolation("MULTIPLE_SCREENS", `Phát hiện kết nối ${details.screens.length} màn hình`);
                    }
                }
            } catch (e) {
                // Trình duyệt không hỗ trợ hoặc từ chối quyền
            }
        }
    }

    async triggerViolation(type, details) {
        const now = Date.now();
        // Debounce để tránh gửi liên tiếp cùng một hành vi trong vòng threshold
        if (now - this.lastViolationTimestamp < this.debounceThresholdMs) {
            return;
        }
        this.lastViolationTimestamp = now;

        console.warn(`[VI PHẠM PHÒNG THI] ${type}: ${details}`);

        try {
            const result = await reportViolation(this.examId, type, details);
            this.currentViolations = result.currentViolationsCount;

            if (this.onViolationReported) {
                this.onViolationReported(result);
            }

            if (result.autoSubmitted && this.onAutoSubmitTriggered) {
                this.stopMonitoring();
                this.onAutoSubmitTriggered(result);
            }
        } catch (err) {
            console.error("Lỗi khi gửi báo cáo vi phạm lên máy chủ:", err.message);
        }
    }
}
