package com.hung.wms.common.service;

import java.util.function.Function;
import java.util.function.Supplier;
import java.util.UUID;

public interface CreateRequestService {
    <T> T run(UUID key, Object request, Supplier<T> create, Function<T, String> idOf, Function<String, T> load);
}
