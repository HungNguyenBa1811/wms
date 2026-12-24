package com.hung.wms.purchaseorder.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.PurchasingClientProperties;
import java.util.Set;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class CatalogClient {
    private final ServiceClient catalog;

    public CatalogClient(PurchasingClientProperties properties, LoadBalancerClient loadBalancer) {
        catalog = new ServiceClient("Catalog service", properties.catalogUrl(), loadBalancer);
    }

    public Set<String> activeIds(Set<String> ids) {
        return catalog.call(client -> client.post().uri("/internal/products/active-ids")
                .body(ids).retrieve().body(new ParameterizedTypeReference<Set<String>>() {}));
    }
}
