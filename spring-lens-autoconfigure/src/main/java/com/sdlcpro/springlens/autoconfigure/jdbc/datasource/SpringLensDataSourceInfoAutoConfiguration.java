package com.sdlcpro.springlens.autoconfigure.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.autoconfigure.jdbc.DatasourceInterceptorConfiguration;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Role;

@AutoConfiguration
@SpringLensInternalComponent
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@EnableConfigurationProperties(SpringLensJdbcDataSourceProperties.class)
@ConditionalOnProperty(
        prefix = "spring.lens.jdbc.datasource",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Import({
        DatasourceInterceptorConfiguration.class,
        DataSourceInfoCollectorConfiguration.class,
        DataSourceInfoStorageConfiguration.class,
        DataSourceInfoHttpExposureConfiguration.class
})
public class SpringLensDataSourceInfoAutoConfiguration {

}
