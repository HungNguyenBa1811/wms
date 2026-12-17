package com.hung.wms.purchaseorder.client;

import com.hung.wms.common.client.ServiceClient;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class CatalogClient {
    private final ServiceClient catalog;

    public CatalogClient(@Value("${wms.services.catalog-url}") String url) {
        catalog = new ServiceClient("Catalog service", url);
    }

    public Set<String> activeIds(Set<String> ids) {
        return catalog.call(client -> client.post().uri("/internal/products/active-ids")
                .body(ids).retrieve().body(new ParameterizedTypeReference<Set<String>>() {}));
    }
}
