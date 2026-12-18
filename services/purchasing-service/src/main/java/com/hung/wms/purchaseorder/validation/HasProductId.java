package com.hung.wms.purchaseorder.validation;

// A request line that names a product: lets @UniqueProductIds check both PO items and receive lines
public interface HasProductId {
    String getProductId();
}
