import { icon } from "../utils/icons.js";

export function showModal({
    title,
    body,
    bodyHtml,
    confirmText = "Xác nhận",
    cancelText = "Hủy bỏ",
    variant = "primary",
    onConfirm
}) {
    const backdrop = document.createElement("div");
    backdrop.className = "modal-backdrop";
    backdrop.setAttribute("role", "dialog");
    backdrop.setAttribute("aria-modal", "true");

    const btnClass = variant === "danger" ? "btn-danger" : "btn-primary";

    backdrop.innerHTML = `
        <div class="modal-content">
            <div class="card-header" style="margin-bottom: 1rem;">
                <h3 class="card-title">${escapeHtml(title)}</h3>
                <button type="button" class="btn-icon btn-close-x" aria-label="Đóng hộp thoại">${icon("x")}</button>
            </div>
            <div class="modal-body" style="color: var(--text-secondary); font-size: 0.95rem; line-height: 1.6;">
                ${bodyHtml ? bodyHtml : `<p>${escapeHtml(body)}</p>`}
            </div>
            <div class="modal-footer">
                ${cancelText ? `<button type="button" class="btn btn-secondary btn-cancel">${escapeHtml(cancelText)}</button>` : ""}
                <button type="button" class="btn ${btnClass} btn-confirm">${escapeHtml(confirmText)}</button>
            </div>
        </div>
    `;

    document.body.appendChild(backdrop);

    const btnConfirm = backdrop.querySelector(".btn-confirm");
    const btnCancel = backdrop.querySelector(".btn-cancel");
    const btnCloseX = backdrop.querySelector(".btn-close-x");

    const close = () => {
        document.removeEventListener("keydown", onKeyDown);
        if (backdrop.parentElement) backdrop.parentElement.removeChild(backdrop);
    };

    const onKeyDown = (e) => {
        if (e.key === "Escape") close();
    };

    document.addEventListener("keydown", onKeyDown);

    btnConfirm.addEventListener("click", () => {
        close();
        if (onConfirm) onConfirm();
    });

    btnCancel?.addEventListener("click", close);
    btnCloseX.addEventListener("click", close);
    backdrop.addEventListener("click", (e) => {
        if (e.target === backdrop) close();
    });

    btnConfirm.focus();
}

function escapeHtml(str) {
    if (!str) return "";
    return String(str).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
