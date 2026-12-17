package com.hung.wms.product.controller;

import com.hung.wms.product.service.ProductLookupService;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@RequiredArgsConstructor
public class InternalProductController {
    private final ProductLookupService products;

    @PostMapping("/internal/products/active-ids")
    public List<String> activeIds(@RequestBody Set<String> ids) {
        return products.activeIds(ids);
    }
}
