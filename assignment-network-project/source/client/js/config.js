// File cau hinh tap trung URL Backend cho he thong EDUNETWORK
const isLocalDev = window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
const isNginxOrSamePort = window.location.port === "80" || window.location.port === "8080" || window.location.port === "";

export const API_BASE_URL = isLocalDev
    ? (isNginxOrSamePort ? "" : "http://localhost:8080")
    : "https://edunetwork-backend-kt9v.onrender.com";

export const WS_BASE_URL = isLocalDev
    ? (isNginxOrSamePort ? ((window.location.protocol === "https:" ? "wss://" : "ws://") + window.location.host + "/ws") : "ws://localhost:8080/ws")
    : "wss://edunetwork-backend-kt9v.onrender.com/ws";
