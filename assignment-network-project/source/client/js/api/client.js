import { API_BASE_URL } from "../config.js";

// Luu Access Token hoan toan trong bo nho RAM cua JavaScript
// TUYET DOI KHONG LUU ACCESS TOKEN VAO LOCALSTORAGE HOAC SESSIONSTORAGE
const TOKEN_STORAGE_KEY = "edunetwork_access_token";
let inMemoryAccessToken = sessionStorage.getItem(TOKEN_STORAGE_KEY) || null;
let isRefreshing = false;
let refreshSubscribers = [];

function subscribeTokenRefresh(cb) {
    refreshSubscribers.push(cb);
}

function onRefreshed(token) {
    refreshSubscribers.forEach((cb) => cb(token));
    refreshSubscribers = [];
}

export function setAccessToken(token) {
    inMemoryAccessToken = token;
    if (token) {
        sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
    } else {
        sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    }
}

export function getAccessToken() {
    if (!inMemoryAccessToken) {
        inMemoryAccessToken = sessionStorage.getItem(TOKEN_STORAGE_KEY) || null;
    }
    return inMemoryAccessToken;
}

export async function httpClient(endpoint, options = {}) {
    const url = `${API_BASE_URL}${endpoint}`;
    const headers = options.headers ? { ...options.headers } : {};

    if (inMemoryAccessToken) {
        headers["Authorization"] = `Bearer ${inMemoryAccessToken}`;
    }

    if (!headers["Content-Type"] && !(options.body instanceof FormData)) {
        headers["Content-Type"] = "application/json";
    }

    const config = {
        ...options,
        headers,
        credentials: "include", // Bat buoc gui kem HttpOnly cookie refreshToken
    };

    let response = await fetch(url, config);

    // Neu het han access token (401), tien hanh tu dong lam moi qua refresh token
    if (response.status === 401 && !endpoint.includes("/api/auth/login") && !endpoint.includes("/api/auth/refresh")) {
        if (!isRefreshing) {
            isRefreshing = true;
            try {
                const refreshRes = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
                    method: "POST",
                    credentials: "include",
                });

                if (refreshRes.ok) {
                    const refreshData = await refreshRes.json();
                    setAccessToken(refreshData.accessToken);
                    onRefreshed(refreshData.accessToken);
                } else {
                    inMemoryAccessToken = null;
                    onRefreshed(null);
                }
            } catch (err) {
                inMemoryAccessToken = null;
                onRefreshed(null);
            } finally {
                isRefreshing = false;
            }
        }

        // Doi phien refresh hoan tat
        const retryToken = await new Promise((resolve) => {
            subscribeTokenRefresh((token) => resolve(token));
        });

        if (retryToken) {
            config.headers["Authorization"] = `Bearer ${retryToken}`;
            response = await fetch(url, config);
        } else {
            // Refresh that bai, chuyen huong ve dang nhap
            inMemoryAccessToken = null;
            if (!window.location.pathname.includes("login.html") && !window.location.pathname.includes("register.html")) {
                window.location.href = "/pages/login.html";
            }
            throw new Error("Phien dang nhap da het han. Vui long dang nhap lai.");
        }
    }

    if (!response.ok) {
        let errorMessage = "Da xay ra loi khi gui yeu cau";
        try {
            const errData = await response.json();
            errorMessage = errData.message || errorMessage;
        } catch (e) {
            errorMessage = `Loi HTTP ${response.status}: ${response.statusText}`;
        }
        throw new Error(errorMessage);
    }

    if (response.status === 204) {
        return null;
    }

    const contentType = response.headers.get("content-type");
    if (contentType && contentType.includes("application/json")) {
        return await response.json();
    } else {
        return await response.blob();
    }
}
