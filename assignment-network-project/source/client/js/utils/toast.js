import { icon } from "../utils/icons.js";

export function showToast(message, type = "info") {
    let container = document.getElementById("toast-container");
    if (!container) {
        container = document.createElement("div");
        container.id = "toast-container";
        container.setAttribute("aria-live", "polite");
        document.body.appendChild(container);
    }

    const iconMap = {
        success: "checkCircle",
        error: "alertTriangle",
        warning: "alertTriangle",
        info: "info"
    };

    const toast = document.createElement("div");
    toast.className = `toast ${type}`;
    toast.setAttribute("role", "status");

    const iconWrap = document.createElement("span");
    iconWrap.className = "toast-icon";
    iconWrap.style.display = "inline-flex";
    iconWrap.style.flexShrink = "0";
    iconWrap.innerHTML = icon(iconMap[type] || "info");

    const textSpan = document.createElement("span");
    textSpan.style.flex = "1";
    textSpan.textContent = message;

    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.className = "btn-icon";
    closeBtn.style.width = "26px";
    closeBtn.style.height = "26px";
    closeBtn.setAttribute("aria-label", "Đóng thông báo");
    closeBtn.innerHTML = icon("x");

    const dismiss = () => {
        toast.style.opacity = "0";
        toast.style.transform = "translateY(6px)";
        toast.style.transition = "opacity 180ms ease, transform 180ms ease";
        setTimeout(() => {
            if (toast.parentElement) toast.parentElement.removeChild(toast);
        }, 180);
    };

    closeBtn.addEventListener("click", dismiss);

    toast.appendChild(iconWrap);
    toast.appendChild(textSpan);
    toast.appendChild(closeBtn);
    container.appendChild(toast);

    setTimeout(dismiss, 4200);
}
