(() => {
    const menuButton = document.querySelector("[data-open-menu]");
    const sidebar = document.querySelector(".app-sidebar");
    const backdrop = document.querySelector(".nav-backdrop");
    const workspace = document.querySelector(".app-workspace");

    function setMenu(open) {
        document.body.classList.toggle("nav-open", open);
        menuButton?.setAttribute("aria-expanded", String(open));
        if (backdrop) backdrop.hidden = !open;
        if (workspace) workspace.inert = open;
        if (sidebar) sidebar.inert = !open && window.matchMedia("(max-width: 1023px)").matches;
        if (open) sidebar?.querySelector("button, a")?.focus();
        else menuButton?.focus();
    }

    menuButton?.addEventListener("click", () => setMenu(true));
    document.querySelectorAll("[data-close-menu]").forEach(button => {
        button.addEventListener("click", () => setMenu(false));
    });
    document.addEventListener("keydown", event => {
        if (!document.body.classList.contains("nav-open")) return;
        if (event.key === "Escape") setMenu(false);
        if (event.key !== "Tab") return;
        const links = [...sidebar.querySelectorAll("button, a[href]")];
        const first = links[0];
        const last = links[links.length - 1];
        if (event.shiftKey && document.activeElement === first) {
            event.preventDefault();
            last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
            event.preventDefault();
            first.focus();
        }
    });
    window.matchMedia("(min-width: 1024px)").addEventListener("change", event => {
        if (event.matches && document.body.classList.contains("nav-open")) setMenu(false);
        if (sidebar) sidebar.inert = !event.matches && !document.body.classList.contains("nav-open");
    });
    if (sidebar) sidebar.inert = window.matchMedia("(max-width: 1023px)").matches;

    const chart = document.querySelector("[data-attendance-chart]");
    if (chart) {
        const colors = ["#1b927e", "#e3a23c", "#dc6973", "#5689d3"];
        const values = ["presentes", "tardanzas", "faltas", "justificados"].map(key => Number(chart.dataset[key]) || 0);
        const total = values.reduce((sum, value) => sum + value, 0);
        if (total > 0) {
            let position = 0;
            const segments = values.map((value, index) => {
                const start = position;
                position += value / total * 100;
                return `${colors[index]} ${start}% ${position}%`;
            });
            chart.style.background = `conic-gradient(${segments.join(",")})`;
        }
    }
})();
