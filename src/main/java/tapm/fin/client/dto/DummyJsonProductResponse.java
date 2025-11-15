package tapm.fin.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record DummyJsonProductResponse(
        long id,
        String title,
        String description,
        @JsonProperty("reviews") List<ReviewDto> reviews
) {
    public record ReviewDto(
            int rating,
            String comment,
            @JsonProperty("reviewerName") String reviewerName,
            @JsonProperty("reviewerEmail") String reviewerEmail,
            String date
    ) {}
}

