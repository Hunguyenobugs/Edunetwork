import { httpClient, setAccessToken } from "./client.js";

const USER_CACHE_KEY = "edunetwork_user_cache";

export async function login(email, password) {
    const data = await httpClient("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
    });
    setAccessToken(data.accessToken);
    sessionStorage.setItem(USER_CACHE_KEY, JSON.stringify(data.user));
    return data;
}

export async function register(email, fullName, password, role) {
    return await httpClient("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({ email, fullName, password, role }),
    });
}

export async function refresh() {
    try {
        const data = await httpClient("/api/auth/refresh", {
            method: "POST",
        });
        setAccessToken(data.accessToken);
        sessionStorage.setItem(USER_CACHE_KEY, JSON.stringify(data.user));
        return data;
    } catch (e) {
        sessionStorage.removeItem(USER_CACHE_KEY);
        setAccessToken(null);
        return null;
    }
}

export async function logout() {
    window.dispatchEvent(new CustomEvent("edunetwork:logout"));
    try {
        await httpClient("/api/auth/logout", {
            method: "POST",
        });
    } catch (e) {
        // Bo qua loi network khi logout
    } finally {
        setAccessToken(null);
        sessionStorage.removeItem(USER_CACHE_KEY);
        window.location.href = "/pages/login.html";
    }
}

export async function getProfile() {
    const user = await httpClient("/api/users/me");
    sessionStorage.setItem(USER_CACHE_KEY, JSON.stringify(user));
    return user;
}

export async function updateProfile(fullName) {
    const user = await httpClient("/api/users/me", {
        method: "PUT",
        body: JSON.stringify({ fullName }),
    });
    sessionStorage.setItem(USER_CACHE_KEY, JSON.stringify(user));
    return user;
}

export async function changePassword(oldPassword, newPassword) {
    return await httpClient("/api/users/change-password", {
        method: "POST",
        body: JSON.stringify({ oldPassword, newPassword }),
    });
}

export function getCurrentUserCached() {
    const raw = sessionStorage.getItem(USER_CACHE_KEY);
    return raw ? JSON.parse(raw) : null;
}
