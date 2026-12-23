(() => {
    "use strict";

    const form = document.querySelector("[data-analysis-form]");

    if (!form) {
        return;
    }

    const submitButton = form.querySelector("[data-analysis-submit]");
    const buttonLabel = form.querySelector("[data-analysis-label]");
    const spinner = form.querySelector("[data-analysis-spinner]");
    const statusMessage = document.querySelector("[data-analysis-status]");

    if (!submitButton || !buttonLabel || !spinner || !statusMessage) {
        return;
    }

    const originalLabel = buttonLabel.textContent.trim();

    let submitting = false;

    function resetSubmissionState() {
        submitting = false;

        submitButton.disabled = false;
        buttonLabel.textContent = originalLabel;
        spinner.hidden = true;

        form.removeAttribute("aria-busy");

        statusMessage.textContent = "";
    }

    form.addEventListener("submit", (event) => {
        if (event.defaultPrevented) {
            return;
        }

        if (submitting) {
            event.preventDefault();
            return;
        }

        submitting = true;

        submitButton.disabled = true;
        buttonLabel.textContent = "Analyzing...";
        spinner.hidden = false;

        form.setAttribute("aria-busy", "true");

        statusMessage.textContent =
            "Analysis request in progress. Please wait while " +
            "the configured AI provider processes this suggestion. " +
            "This may take several seconds.";
    });

    window.addEventListener("pageshow", resetSubmissionState);

    resetSubmissionState();
})();