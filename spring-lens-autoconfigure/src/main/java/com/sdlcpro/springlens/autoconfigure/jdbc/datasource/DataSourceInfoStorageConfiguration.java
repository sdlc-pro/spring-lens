package com.sdlcpro.springlens.autoconfigure.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.repository.jdbc.DataSourceInfoRepository;
import com.sdlcpro.springlens.storage.jdbc.datasource.DataSourceInfoPersistenceHandler;
import com.sdlcpro.springlens.storage.jdbc.datasource.InMemoryDataSourceInfoRepository;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@ConditionalOnClass({InMemoryDataSourceInfoRepository.class})
public class DataSourceInfoStorageConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(DataSourceInfoRepository.class)
    public DataSourceInfoRepository inMemoryDataSourceInfoRepository(SpringLensJdbcDataSourceProperties properties) {
        return new InMemoryDataSourceInfoRepository(properties.getConnectionPoolSnapshot().getMaxEntries());
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean(DataSourceInfoRepository.class)
    @ConditionalOnMissingBean(DataSourceInfoPersistenceHandler.class)
    public DataSourceInfoPersistenceHandler dataSourceInfoPersistenceHandler(
            DataSourceInfoRepository dataSourceInfoRepository) {
        return new DataSourceInfoPersistenceHandler(dataSourceInfoRepository);
    }
}
