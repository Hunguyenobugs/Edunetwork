import { WS_BASE_URL } from "../config.js";
import { getAccessToken, httpClient } from "../api/client.js";

// Client STOMP over WebSocket thuan JavaScript (ES Module)
// Tu dong ket noi lai bang Exponential Backoff, Heartbeat va dong bo lai trang thai
export class StompClient {
    constructor() {
        this.ws = null;
        this.connected = false;
        this.subscriptions = new Map(); // id -> { destination, callback }
        this.subCounter = 0;
        this.reconnectAttempts = 0;
        this.maxReconnectDelay = 30000;
        this.heartbeatTimer = null;
        this.resyncCallbacks = [];
        this.explicitDisconnect = false;
    }

    onResync(callback) {
        this.resyncCallbacks.push(callback);
    }

    connect() {
        this.explicitDisconnect = false;
        const token = getAccessToken();
        if (!token) {
            console.warn("Chua co token xac thuc de ket noi WebSocket");
            return;
        }

        try {
            this.ws = new WebSocket(WS_BASE_URL);
        } catch (e) {
            this.scheduleReconnect();
            return;
        }

        this.ws.onopen = () => {
            // Gui STOMP CONNECT frame voi token trong header
            const connectFrame = [
                "CONNECT",
                "accept-version:1.2",
                "host:localhost",
                `Authorization:Bearer ${token}`,
                "heart-beat:10000,10000",
                "\n"
            ].join("\n") + "\0";

            this.ws.send(connectFrame);
        };

        this.ws.onmessage = (event) => {
            const data = event.data;
            if (data === "\n" || data === "\r\n") {
                // Heartbeat tu server
                return;
            }

            this.handleIncomingFrames(data);
        };

        this.ws.onclose = () => {
            this.connected = false;
            this.stopHeartbeat();
            if (!this.explicitDisconnect) {
                this.scheduleReconnect();
            }
        };

        this.ws.onerror = (err) => {
            console.warn("WebSocket gap loi:", err);
            this.ws.close();
        };
    }

    scheduleReconnect() {
        this.reconnectAttempts++;
        const delay = Math.min(1000 * Math.pow(2, this.reconnectAttempts - 1), this.maxReconnectDelay);
        console.log(`WebSocket se ket noi lai sau ${delay / 1000} giay... (Lan ${this.reconnectAttempts})`);

        setTimeout(() => {
            if (!this.explicitDisconnect) {
                this.connect();
            }
        }, delay);
    }

    handleIncomingFrames(data) {
        const rawFrames = data.split("\0");
        for (const rawFrame of rawFrames) {
            if (!rawFrame.trim()) continue;

            const lines = rawFrame.split("\n");
            const command = lines[0].trim();
            const headers = {};
            let bodyStartIndex = -1;

            for (let i = 1; i < lines.length; i++) {
                const line = lines[i];
                if (line.trim() === "") {
                    bodyStartIndex = i + 1;
                    break;
                }
                const separatorIndex = line.indexOf(":");
                if (separatorIndex !== -1) {
                    const key = line.substring(0, separatorIndex).trim();
                    const value = line.substring(separatorIndex + 1).trim();
                    headers[key] = value;
                }
            }

            const body = bodyStartIndex !== -1 ? lines.slice(bodyStartIndex).join("\n") : "";

            if (command === "CONNECTED") {
                this.connected = true;
                this.reconnectAttempts = 0;
                this.startHeartbeat();
                console.log("WebSocket STOMP da ket noi thanh cong");

                // Dang ky lai cac subscription cu
                for (const [id, sub] of this.subscriptions.entries()) {
                    this.sendSubscribeFrame(id, sub.destination);
                }

                // Goi cac callback resync de dong bo du lieu tu REST API
                this.resyncCallbacks.forEach(cb => {
                    try { cb(); } catch (e) { console.error("Loi khi thuc thi callback resync:", e); }
                });
            } else if (command === "MESSAGE") {
                const subId = headers["subscription"];
                if (subId && this.subscriptions.has(subId)) {
                    const sub = this.subscriptions.get(subId);
                    try {
                        const parsed = body ? JSON.parse(body) : null;
                        sub.callback(parsed, headers);
                    } catch (e) {
                        sub.callback(body, headers);
                    }
                }
            }
        }
    }

    subscribe(destination, callback) {
        const subId = `sub-${this.subCounter++}`;
        this.subscriptions.set(subId, { destination, callback });

        if (this.connected && this.ws && this.ws.readyState === WebSocket.OPEN) {
            this.sendSubscribeFrame(subId, destination);
        }

        return {
            id: subId,
            unsubscribe: () => {
                this.subscriptions.delete(subId);
                if (this.connected && this.ws && this.ws.readyState === WebSocket.OPEN) {
                    const unsubscribeFrame = [
                        "UNSUBSCRIBE",
                        `id:${subId}`,
                        "\n"
                    ].join("\n") + "\0";
                    this.ws.send(unsubscribeFrame);
                }
            }
        };
    }

    send(destination, headers = {}, body = "") {
        if (!this.connected || !this.ws || this.ws.readyState !== WebSocket.OPEN) {
            console.warn("Chua ket noi WebSocket. Khong the gui ban tin");
            return;
        }

        const headerLines = [
            "SEND",
            `destination:${destination}`,
            "content-type:application/json"
        ];

        for (const [k, v] of Object.entries(headers)) {
            headerLines.push(`${k}:${v}`);
        }

        headerLines.push("\n");

        const frame = headerLines.join("\n") + (typeof body === "object" ? JSON.stringify(body) : body) + "\0";
        this.ws.send(frame);
    }

    sendSubscribeFrame(id, destination) {
        const frame = [
            "SUBSCRIBE",
            `id:${id}`,
            `destination:${destination}`,
            "\n"
        ].join("\n") + "\0";
        this.ws.send(frame);
    }

    startHeartbeat() {
        this.stopHeartbeat();
        this.heartbeatTimer = setInterval(() => {
            if (this.ws && this.ws.readyState === WebSocket.OPEN) {
                this.ws.send("\n");
            }
        }, 10000);
    }

    stopHeartbeat() {
        if (this.heartbeatTimer) {
            clearInterval(this.heartbeatTimer);
            this.heartbeatTimer = null;
        }
    }

    disconnect() {
        this.explicitDisconnect = true;
        this.stopHeartbeat();
        if (this.ws) {
            try {
                this.ws.send("DISCONNECT\n\n\0");
                this.ws.close();
            } catch (e) {}
        }
        this.connected = false;
        this.subscriptions.clear();
    }
}
