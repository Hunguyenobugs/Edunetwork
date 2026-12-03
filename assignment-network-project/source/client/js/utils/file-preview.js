import { API_BASE_URL } from "../config.js";

// MODULE XEM VA TAI TEP TIN TRUC TUYEN TRUOC KHI TAI VE
// TUYET DOI KHONG DUNG EMOJI VA KHONG DUNG ICON

export function getFileDownloadUrl(identifier) {
    if (!identifier) return "#";
    const cleanId = String(identifier).trim();
    const base = (API_BASE_URL || "").replace(/\/+$/, "");
    return `${base}/api/files/${encodeURIComponent(cleanId)}?view=false`;
}

export function getFileViewUrl(identifier) {
    if (!identifier) return "#";
    const cleanId = String(identifier).trim();
    const base = (API_BASE_URL || "").replace(/\/+$/, "");
    return `${base}/api/files/${encodeURIComponent(cleanId)}?view=true`;
}

export function formatFileSize(bytes) {
    if (!bytes || bytes <= 0) return "0 B";
    const units = ["B", "KB", "MB", "GB"];
    const i = Math.floor(Math.log(bytes) / Math.log(1024));
    return (bytes / Math.pow(1024, i)).toFixed(1) + " " + units[i];
}

export async function openFilePreviewModal(arg1, arg2, arg3) {
    let identifier, fileName, mimeType;
    if (typeof arg1 === "object" && arg1 !== null) {
        identifier = arg1.identifier;
        fileName = arg1.fileName || "Tep tin";
        mimeType = arg1.mimeType || "";
    } else {
        identifier = arg1;
        fileName = arg2 || "Tep tin";
        mimeType = arg3 || "";
    }

    // Xoa modal cu neu co
    const existingModal = document.getElementById("file-preview-modal");
    if (existingModal) {
        existingModal.remove();
    }

    const downloadUrl = getFileDownloadUrl(identifier);
    const viewUrl = getFileViewUrl(identifier);
    const ext = (fileName.split(".").pop() || "").toLowerCase();

    const isImage = (mimeType && mimeType.startsWith("image/")) || ["png", "jpg", "jpeg", "gif", "webp", "svg"].includes(ext);
    const isPdf = mimeType === "application/pdf" || ext === "pdf";
    const isTextOrCode = (mimeType && mimeType.startsWith("text/")) || ["txt", "csv", "json", "py", "java", "cpp", "c", "html", "css", "js", "sql", "xml", "log", "md"].includes(ext);

    const backdrop = document.createElement("div");
    backdrop.id = "file-preview-modal";
    backdrop.className = "modal-backdrop";
    backdrop.style.zIndex = "9999";

    let contentHtml = "";

    if (isImage) {
        contentHtml = `
            <div style="text-align: center; max-height: 65vh; overflow: auto; padding: 1rem; background: #0f172a; border-radius: var(--radius);">
                <img src="${viewUrl}" alt="${escapeHtml(fileName)}" onerror="this.onerror=null; this.parentElement.innerHTML='<div style=\\'color:#f87171; padding:2rem;\\'>Không thể hiển thị ảnh trực tiếp.<br><br><a href=\\'${downloadUrl}\\' class=\\'btn btn-primary btn-sm\\'>Tải ảnh về máy</a></div>';" style="max-width: 100%; max-height: 60vh; object-fit: contain; border-radius: 4px;">
            </div>
        `;
    } else if (isPdf) {
        contentHtml = `
            <div style="height: 68vh; border: 1px solid var(--border); border-radius: var(--radius); overflow: hidden; background: #525659; display: flex; flex-direction: column;">
                <iframe src="${viewUrl}" style="width: 100%; height: 100%; border: none;"></iframe>
            </div>
        `;
    } else if (isTextOrCode) {
        contentHtml = `
            <div id="file-code-preview-box" style="height: 60vh; overflow: auto; background: #0f172a; color: #f8fafc; padding: 1.25rem; border-radius: var(--radius); font-family: 'Consolas', 'Courier New', monospace; font-size: 0.85rem; line-height: 1.6; white-space: pre-wrap; word-break: break-all;">
                Đang tải nội dung văn bản...
            </div>
        `;
    } else {
        contentHtml = `
            <div style="text-align: center; padding: 2.5rem 1.5rem; background: var(--background); border-radius: var(--radius); border: 1px dashed var(--border);">
                <div style="font-size: 1.1rem; font-weight: 700; color: var(--text-main); margin-bottom: 0.5rem;">
                    ${escapeHtml(fileName)}
                </div>
                <p style="color: var(--text-muted); font-size: 0.9rem; max-width: 480px; margin: 0 auto 1.5rem auto;">
                    Định dạng tệp này [.${ext.toUpperCase()}] không hỗ trợ xem trực tiếp trong trình duyệt. Vui lòng tải về máy để mở bằng ứng dụng phù hợp.
                </p>
                <div style="display: flex; justify-content: center; gap: 0.5rem;">
                    <a href="${downloadUrl}" download="${escapeHtml(fileName)}" class="btn btn-primary">
                        Tải về máy
                    </a>
                </div>
            </div>
        `;
    }

    backdrop.innerHTML = `
        <div class="modal-content" style="max-width: 900px; width: 94%; max-height: 92vh; display: flex; flex-direction: column;">
            <div class="card-header" style="display: flex; justify-content: space-between; align-items: center; padding-bottom: 0.75rem;">
                <div style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 60%;">
                    <h3 class="card-title" style="font-size: 1.1rem; margin-bottom: 0;">${escapeHtml(fileName)}</h3>
                    <span style="font-size: 0.75rem; color: var(--text-muted);">Xem tệp trực tuyến</span>
                </div>
                <div style="display: flex; gap: 0.5rem; align-items: center;">
                    <a href="${viewUrl}" target="_blank" rel="noopener noreferrer" class="btn btn-secondary btn-sm">Mở tab mới</a>
                    <a href="${downloadUrl}" download="${escapeHtml(fileName)}" class="btn btn-primary btn-sm">Tải về</a>
                    <button type="button" class="btn btn-secondary btn-sm btn-close-preview">Đóng</button>
                </div>
            </div>
            <div class="modal-body" style="padding: 1rem 0; flex: 1; min-height: 0; overflow-y: auto;">
                ${contentHtml}
            </div>
        </div>
    `;

    document.body.appendChild(backdrop);

    const btnClose = backdrop.querySelector(".btn-close-preview");
    if (btnClose) {
        btnClose.addEventListener("click", () => backdrop.remove());
    }

    backdrop.addEventListener("click", (e) => {
        if (e.target === backdrop) {
            backdrop.remove();
        }
    });

    // Neu la text/code, tien hanh fetch noi dung
    if (isTextOrCode) {
        try {
            const res = await fetch(viewUrl);
            if (res.ok) {
                const text = await res.text();
                const codeBox = document.getElementById("file-code-preview-box");
                if (codeBox) {
                    codeBox.textContent = text || "(Tệp rỗng không có nội dung)";
                }
            } else {
                const codeBox = document.getElementById("file-code-preview-box");
                if (codeBox) {
                    codeBox.textContent = "Không thể tải nội dung xem trước của tệp (Mã lỗi: " + res.status + ")";
                }
            }
        } catch (err) {
            const codeBox = document.getElementById("file-code-preview-box");
            if (codeBox) {
                codeBox.textContent = "Lỗi kết nối khi tải nội dung: " + err.message;
            }
        }
    }
}

function escapeHtml(str) {
    if (!str) return "";
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
