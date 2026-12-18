package com.hung.wms.purchaseorder.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// The user who received the PO, as stored on the PO (id + username from the JWT). Details (email, role) belong
// to identity-service
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReceivedByResponse {
    private String id, username;
}
