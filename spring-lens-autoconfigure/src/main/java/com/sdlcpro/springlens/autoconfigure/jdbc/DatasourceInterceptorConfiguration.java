package com.sdlcpro.springlens.autoconfigure.jdbc;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.jdbc.interception.ConnectionLifecycleListener;
import com.sdlcpro.springlens.insight.jdbc.interception.DataSourceBeanPostProcessor;
import com.sdlcpro.springlens.insight.jdbc.interception.SqlExecutionListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
public class DatasourceInterceptorConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(DataSourceBeanPostProcessor.class)
    public DataSourceBeanPostProcessor datasourceBeanPostProcessor(
            ObjectProvider<ConnectionLifecycleListener> connectionLifecycleListenerProvider,
            ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider) {
        return new DataSourceBeanPostProcessor(connectionLifecycleListenerProvider, queryExecutionListenerProvider);
    }
}
