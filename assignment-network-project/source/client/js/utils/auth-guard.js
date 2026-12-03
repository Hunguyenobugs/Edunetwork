import { refresh, getCurrentUserCached } from "../api/auth.js";
import { getAccessToken } from "../api/client.js";

export async function requireAuth(allowedRoles = []) {
    let token = getAccessToken();
    let user = getCurrentUserCached();

    if (!token) {
        // Trang vừa load lại hoặc mở tab mới, gọi refresh để lấy access token từ HttpOnly cookie
        const res = await refresh();
        if (!res || !res.accessToken) {
            window.location.href = "/pages/login.html";
            return null;
        }
        user = res.user;
    }

    if (allowedRoles.length > 0 && user) {
        if (!allowedRoles.includes(user.role)) {
            alert("Bạn không có quyền truy cập vào trang này.");
            window.location.href = "/pages/dashboard.html";
            return null;
        }
    }

    return user;
}
