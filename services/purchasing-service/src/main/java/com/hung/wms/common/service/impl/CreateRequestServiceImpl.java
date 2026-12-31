package com.hung.wms.common.service.impl;

import com.hung.wms.common.exception.RequestKeyReusedException;
import com.hung.wms.common.repository.CreateRequestRepository;
import com.hung.wms.common.service.CreateRequestService;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class CreateRequestServiceImpl implements CreateRequestService {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private CreateRequestRepository requests;

    @Override
    // Must be the first statement of the transaction, or load() may read a snapshot older than the first request
    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T run(UUID key, Object request, Supplier<T> create, Function<T, String> idOf, Function<String, T> load) {
        if (key == null) return create.get();

        String payload = JSON.writeValueAsString(request);
        requests.claim(key.toString(), payload);
        var saved = requests.findByIdForUpdate(key.toString()).orElseThrow();
        if (!saved.getPayload().equals(payload)) throw new RequestKeyReusedException();
        if (saved.getResourceId() != null) return load.apply(saved.getResourceId());

        T created = create.get();
        saved.setResourceId(idOf.apply(created));
        return created;
    }
}
