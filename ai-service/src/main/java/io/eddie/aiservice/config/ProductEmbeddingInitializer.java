package io.eddie.aiservice.config;

import io.eddie.aiservice.model.ProductDescription;
import io.eddie.aiservice.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
//@Component
@RequiredArgsConstructor
public class ProductEmbeddingInitializer implements ApplicationRunner {

    private final RecommendationService recommendationService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try {
            List<ProductDescription> products = fetchProductsFromDatabase();
            int count = 0;
            for (ProductDescription product : products) {
                try {
                    recommendationService.upsert(product);
                    count++;
                } catch (Exception e) {
                    log.error("Failed to embed product: code={}, name={}",
                        product.productCode(), product.productName(), e);
                }
            }
        } catch (Exception e) {
            throw e;
        }
    }

    private List<ProductDescription> fetchProductsFromDatabase() {
        String sql = """
            SELECT
                p.code AS product_code,
                p.name AS product_name,
                p.description AS product_description,
                p.price AS product_price,
                c_middle.code AS category_middle_code,
                c_middle.name AS category_middle_name,
                c_large.code AS category_large_code,
                c_large.name AS category_large_name
            FROM
                product p
            INNER JOIN
                category c_middle ON p.category_code = c_middle.code
            LEFT JOIN
                category c_large ON c_middle.parent_id = c_large.id
            WHERE
                p.delete_status = 'N'
            """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
            new ProductDescription(
                rs.getString("product_code"),
                rs.getString("product_name"),
                rs.getString("product_description"),
                rs.getInt("product_price"),
                rs.getString("category_large_code") == null ? "" : rs.getString("category_large_code"),
                rs.getString("category_large_name") == null ? "" : rs.getString("category_large_name"),
                rs.getString("category_middle_code") == null ? "" : rs.getString("category_middle_code"),
                rs.getString("category_middle_name") == null ? "" : rs.getString("category_middle_name")
            )
        );
    }
}
