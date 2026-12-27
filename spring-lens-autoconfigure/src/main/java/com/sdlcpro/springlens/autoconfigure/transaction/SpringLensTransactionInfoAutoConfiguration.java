package com.sdlcpro.springlens.autoconfigure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.autoconfigure.jdbc.DatasourceInterceptorConfiguration;
import com.sdlcpro.springlens.autoconfigure.jdbc.sql.SqlExecutionInfoCollectorConfiguration;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Role;
import org.springframework.transaction.PlatformTransactionManager;

@AutoConfiguration
@SpringLensInternalComponent
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@EnableConfigurationProperties(SpringLensTransactionProperties.class)
@ConditionalOnProperty(
        prefix = "spring.lens.transaction",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@ConditionalOnClass(PlatformTransactionManager.class)
@Import({
        DatasourceInterceptorConfiguration.class,
        SqlExecutionInfoCollectorConfiguration.class,
        TransactionExecutionInfoCollectorConfiguration.class,
        TransactionExecutionInfoStorageConfiguration.class,
        TransactionManagerInterceptorConfiguration.class,
        TransactionExecutionInfoHttpExposureConfiguration.class
})
public class SpringLensTransactionInfoAutoConfiguration {

}
