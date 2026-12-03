// Native HTML5 Canvas charts for Edunetwork Statistics (no external chart libraries)

function prepareHiDpiCanvas(canvas) {
    const dpr = window.devicePixelRatio || 1;
    const rect = canvas.getBoundingClientRect();
    const cssWidth = rect.width > 0 ? rect.width : (canvas.width || 480);
    const cssHeight = rect.height > 0 ? rect.height : (canvas.height || 260);

    canvas.width = Math.round(cssWidth * dpr);
    canvas.height = Math.round(cssHeight * dpr);

    const ctx = canvas.getContext("2d");
    if (!ctx) return null;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    return { ctx, width: cssWidth, height: cssHeight };
}

function drawRoundedTopBar(ctx, x, y, w, h, r) {
    if (h <= 0) return;
    const radius = Math.min(r, w / 2, h);
    ctx.beginPath();
    ctx.moveTo(x, y + h);
    ctx.lineTo(x, y + radius);
    ctx.quadraticCurveTo(x, y, x + radius, y);
    ctx.lineTo(x + w - radius, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + radius);
    ctx.lineTo(x + w, y + h);
    ctx.closePath();
    ctx.fill();
}

export function drawScoreDistributionChart(canvasId, distribution) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || !distribution) return;

    const prepared = prepareHiDpiCanvas(canvas);
    if (!prepared) return;
    const { ctx, width, height } = prepared;

    ctx.clearRect(0, 0, width, height);

    const labels = Object.keys(distribution);
    const values = Object.values(distribution);
    if (labels.length === 0) return;

    const maxVal = Math.max(...values, 4);
    const padLeft = 42;
    const padRight = 18;
    const padTop = 30;
    const padBottom = 38;
    const chartWidth = width - padLeft - padRight;
    const chartHeight = height - padTop - padBottom;

    // Horizontal gridlines
    ctx.strokeStyle = "#E2E8F0";
    ctx.lineWidth = 1;
    ctx.font = "500 11px 'Be Vietnam Pro', sans-serif";
    ctx.fillStyle = "#64748B";
    ctx.textAlign = "right";

    const steps = 4;
    for (let s = 0; s <= steps; s++) {
        const yPos = padTop + chartHeight - (s / steps) * chartHeight;
        const tickVal = Math.round((s / steps) * maxVal);
        ctx.beginPath();
        ctx.moveTo(padLeft, yPos);
        ctx.lineTo(width - padRight, yPos);
        ctx.stroke();
        ctx.fillText(String(tickVal), padLeft - 8, yPos + 4);
    }

    // Bars
    const slotWidth = chartWidth / labels.length;
    const barWidth = Math.min(44, Math.max(18, slotWidth * 0.56));

    labels.forEach((label, i) => {
        const val = values[i] || 0;
        const barHeight = (val / maxVal) * chartHeight;
        const x = padLeft + i * slotWidth + (slotWidth - barWidth) / 2;
        const y = padTop + chartHeight - barHeight;

        ctx.fillStyle = "#0D9488";
        drawRoundedTopBar(ctx, x, y, barWidth, barHeight, 5);

        // Value label
        ctx.fillStyle = "#0F172A";
        ctx.font = "600 11px 'JetBrains Mono', monospace";
        ctx.textAlign = "center";
        ctx.fillText(String(val), x + barWidth / 2, Math.max(padTop - 6, y - 6));

        // X-axis label
        ctx.fillStyle = "#475569";
        ctx.font = "500 11px 'Be Vietnam Pro', sans-serif";
        ctx.fillText(label, x + barWidth / 2, height - padBottom + 18);
    });

    // Axis title
    ctx.fillStyle = "#64748B";
    ctx.font = "600 11px 'Be Vietnam Pro', sans-serif";
    ctx.textAlign = "left";
    ctx.fillText("Số thí sinh", padLeft, 15);
}

export function drawQuestionStatsChart(canvasId, questionStats) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || !questionStats) return;

    const prepared = prepareHiDpiCanvas(canvas);
    if (!prepared) return;
    const { ctx, width, height } = prepared;

    ctx.clearRect(0, 0, width, height);

    const items = questionStats.slice(0, 10);
    if (items.length === 0) return;

    const padLeft = 42;
    const padRight = 18;
    const padTop = 30;
    const padBottom = 38;
    const chartWidth = width - padLeft - padRight;
    const chartHeight = height - padTop - padBottom;

    // Horizontal gridlines (0% to 100%)
    ctx.strokeStyle = "#E2E8F0";
    ctx.lineWidth = 1;
    ctx.font = "500 11px 'Be Vietnam Pro', sans-serif";
    ctx.fillStyle = "#64748B";
    ctx.textAlign = "right";

    [0, 25, 50, 75, 100].forEach(pct => {
        const yPos = padTop + chartHeight - (pct / 100) * chartHeight;
        ctx.beginPath();
        ctx.moveTo(padLeft, yPos);
        ctx.lineTo(width - padRight, yPos);
        ctx.stroke();
        ctx.fillText(`${pct}%`, padLeft - 6, yPos + 4);
    });

    const slotWidth = chartWidth / items.length;
    const barWidth = Math.min(38, Math.max(14, slotWidth * 0.56));

    items.forEach((item, i) => {
        const percent = Math.min(100, Math.max(0, item.correctPercentage || 0));
        const barHeight = (percent / 100) * chartHeight;
        const x = padLeft + i * slotWidth + (slotWidth - barWidth) / 2;
        const y = padTop + chartHeight - barHeight;

        ctx.fillStyle = percent >= 50 ? "#16A34A" : "#DC2626";
        drawRoundedTopBar(ctx, x, y, barWidth, barHeight, 5);

        ctx.fillStyle = "#0F172A";
        ctx.font = "600 10.5px 'JetBrains Mono', monospace";
        ctx.textAlign = "center";
        ctx.fillText(`${percent}%`, x + barWidth / 2, Math.max(padTop - 6, y - 6));

        ctx.fillStyle = "#475569";
        ctx.font = "500 11px 'Be Vietnam Pro', sans-serif";
        ctx.fillText(`C${item.questionOrder}`, x + barWidth / 2, height - padBottom + 18);
    });

    ctx.fillStyle = "#64748B";
    ctx.font = "600 11px 'Be Vietnam Pro', sans-serif";
    ctx.textAlign = "left";
    ctx.fillText("Tỷ lệ làm đúng (%)", padLeft, 15);
}
