package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.AcquisitionCategoryOption;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Available library category for acquisition classification"
)
public record AcquisitionCategoryResponse(

        @Schema(example = "TECHNOLOGY_COMPUTING")
        String code,

        @Schema(example = "Technology & Computing")
        String name
) {

    public static AcquisitionCategoryResponse from(
            AcquisitionCategoryOption option
    ) {
        return new AcquisitionCategoryResponse(
                option.code(),
                option.name()
        );
    }
}