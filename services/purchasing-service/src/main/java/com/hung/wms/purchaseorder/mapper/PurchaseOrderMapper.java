package com.hung.wms.purchaseorder.mapper;

import com.hung.wms.purchaseorder.dto.internal.ReceiptError;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderItemResponse;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.dto.response.ReceivedByResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import java.util.ArrayList;
import java.util.List;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

@Component
public class PurchaseOrderMapper {
    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MessageSource messageSource;

    public PurchaseOrderEntity toEntity(PurchaseOrderRequest request) {
        return modelMapper.map(request, PurchaseOrderEntity.class);
    }

    public PurchaseOrderItemEntity toItemEntity(PurchaseOrderItemRequest request) {
        return modelMapper.map(request, PurchaseOrderItemEntity.class);
    }

    public PurchaseOrderResponse toResponse(PurchaseOrderEntity purchaseOrder) {
        PurchaseOrderResponse response = modelMapper.map(purchaseOrder, PurchaseOrderResponse.class);
        List<PurchaseOrderItemResponse> items = new ArrayList<>();
        for (PurchaseOrderItemEntity item : purchaseOrder.getPurchaseOrderItems()) {
            items.add(modelMapper.map(item, PurchaseOrderItemResponse.class));
        }
        response.setItems(items);
        response.setLastError(translate(purchaseOrder.getLastError()));
        if (purchaseOrder.getReceivedById() != null)
            response.setReceivedBy(new ReceivedByResponse(purchaseOrder.getReceivedById(), purchaseOrder.getReceivedByUsername()));
        return response;
    }

    private String translate(String lastError) {
        if (lastError == null) return null;
        try {
            ReceiptError error = ReceiptError.fromJson(lastError);
            return messageSource.getMessage(error.key(), error.args().toArray(), error.key(), LocaleContextHolder.getLocale());
        } catch (JacksonException ex) {
            // Saved as a plain sentence before localization
            return lastError;
        }
    }
}
