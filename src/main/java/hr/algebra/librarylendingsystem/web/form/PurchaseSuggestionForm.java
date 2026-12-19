package hr.algebra.librarylendingsystem.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PurchaseSuggestionForm {

    @NotBlank(message = "Suggested title is required.")
    @Size(
            max = 255,
            message = "Suggested title must not exceed 255 characters."
    )
    private String suggestedTitle;

    @NotBlank(message = "Description is required.")
    @Size(
            max = 4000,
            message = "Description must not exceed 4000 characters."
    )
    private String description;

    public String getSuggestedTitle() {
        return suggestedTitle;
    }

    public void setSuggestedTitle(String suggestedTitle) {
        this.suggestedTitle = suggestedTitle == null
                ? null
                : suggestedTitle.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null
                ? null
                : description.trim();
    }
}