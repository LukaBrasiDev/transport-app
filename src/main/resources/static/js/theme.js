(function () {
    var root = document.documentElement;
    var storageKey = "agrotruck-theme";
    var storedTheme = null;

    try {
        storedTheme = window.localStorage.getItem(storageKey);
    } catch (error) {
        storedTheme = null;
    }

    var systemPrefersDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
    var initialTheme = storedTheme === "dark" || storedTheme === "light"
        ? storedTheme
        : (systemPrefersDark ? "dark" : "light");

    function applyTheme(theme, persist) {
        root.setAttribute("data-theme", theme);

        if (persist) {
            try {
                window.localStorage.setItem(storageKey, theme);
            } catch (error) {
                // Keep the chosen theme for this page when browser storage is unavailable.
            }
        }

        var buttons = document.querySelectorAll("[data-theme-toggle]");
        Array.prototype.forEach.call(buttons, function (button) {
            button.setAttribute("aria-pressed", theme === "dark" ? "true" : "false");
            button.textContent = theme === "dark" ? "Tryb ciemny" : "Tryb jasny";
        });
    }

    applyTheme(initialTheme, false);

    document.addEventListener("DOMContentLoaded", function () {
        applyTheme(root.getAttribute("data-theme") || initialTheme, false);
    });

    document.addEventListener("click", function (event) {
        var button = event.target.closest("[data-theme-toggle]");
        if (!button) {
            return;
        }

        var nextTheme = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
        applyTheme(nextTheme, true);
    });
})();