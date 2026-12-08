package com.sdlcpro.springlens.autoconfigure.jdbc.sql;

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
@EnableConfigurationProperties(SpringLensJdbcSqlProperties.class)
@ConditionalOnProperty(
        prefix = "spring.lens.jdbc.sql",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Import({
        DatasourceInterceptorConfiguration.class,
        SqlExecutionInfoCollectorConfiguration.class,
        SqlExecutionInfoStorageConfiguration.class,
        SqlExecutionInfoHttpExposureConfiguration.class
})
public class SpringLensSqlExecutionInfoAutoConfiguration {

}
