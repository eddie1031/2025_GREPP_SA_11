package io.eddie.aiservice.model;

import javax.validation.constraints.Size;
import java.util.List;

public record RecommendItemRequest(
        @Size(min=3) List<ProductDescription> cartItems
) {
}
