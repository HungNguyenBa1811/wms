package com.hung.wms.common.config;

import org.modelmapper.ModelMapper;

public interface ModelMapperCustomizer {
    void customize(ModelMapper modelMapper);
}
