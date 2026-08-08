(function () {
    const STORAGE_KEY = "diningVerseTheme";

    function readTheme() {
        const saved = localStorage.getItem(STORAGE_KEY);
        if (saved === "light" || saved === "dark") return saved;
        return "dark";
    }

    function applyTheme(theme) {
        const normalized = theme === "light" ? "light" : "dark";
        document.documentElement.dataset.theme = normalized;
        localStorage.setItem(STORAGE_KEY, normalized);

        document.querySelectorAll("[data-theme-toggle]").forEach((button) => {
            const nextIsLight = normalized === "dark";
            button.textContent = nextIsLight ? "☀ Light Mode" : "☾ Dark Mode";
            button.setAttribute("aria-label", nextIsLight ? "Switch to light mode" : "Switch to dark mode");
            button.setAttribute("title", nextIsLight ? "Switch to light mode" : "Switch to dark mode");
        });
    }

    applyTheme(readTheme());

    document.addEventListener("DOMContentLoaded", function () {
        applyTheme(readTheme());
        document.querySelectorAll("[data-theme-toggle]").forEach((button) => {
            button.addEventListener("click", function () {
                applyTheme(document.documentElement.dataset.theme === "light" ? "dark" : "light");
            });
        });
    });
})();
