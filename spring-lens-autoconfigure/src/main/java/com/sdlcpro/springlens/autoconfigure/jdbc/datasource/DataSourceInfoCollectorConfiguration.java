package com.sdlcpro.springlens.autoconfigure.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.jdbc.datasource.DataSourceInfoCollector;
import com.sdlcpro.springlens.listener.jdbc.DataSourceInfoCollectionListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadataProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

import javax.sql.DataSource;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
class DataSourceInfoCollectorConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public DataSourceInfoCollector dataSourceInfoCollector(
            ObjectProvider<DataSource> dataSourceProvider,
            ObjectProvider<DataSourceInfoCollectionListener> dataSourceInfoCollectionListenerProvider,
            ObjectProvider<DataSourcePoolMetadataProvider> poolMetadataProvider) {
        return new DataSourceInfoCollector(
                dataSourceProvider,
                dataSourceInfoCollectionListenerProvider,
                poolMetadataProvider
        );
    }
}
