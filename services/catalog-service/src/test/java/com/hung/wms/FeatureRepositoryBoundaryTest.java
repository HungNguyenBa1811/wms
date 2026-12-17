package com.hung.wms;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

class FeatureRepositoryBoundaryTest {
    @Test
    void servicesAndControllersOnlyInjectRepositoriesFromTheirOwnFeature() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Service.class));
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        var components = scanner.findCandidateComponents("com.hung.wms");
        assertThat(components).isNotEmpty();
        for (var component : components) {
            Class<?> owner = Class.forName(component.getBeanClassName());
            String feature = owner.getPackageName().split("\\.")[3];
            for (Field field : owner.getDeclaredFields()) {
                String dependencyPackage = field.getType().getPackageName();
                if (dependencyPackage.startsWith("com.hung.wms.") && dependencyPackage.contains(".repository")) {
                    String repositoryFeature = dependencyPackage.split("\\.")[3];
                    assertThat(repositoryFeature)
                            .as("%s.%s must access another feature through a service", owner.getName(), field.getName())
                            .isIn(feature, "common");
                }
            }
        }
    }
}
