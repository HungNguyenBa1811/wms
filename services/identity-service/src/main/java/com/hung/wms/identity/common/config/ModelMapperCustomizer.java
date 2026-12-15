package com.hung.wms.identity.common.config;

import org.modelmapper.ModelMapper;

public interface ModelMapperCustomizer {
    void customize(ModelMapper modelMapper);
}
