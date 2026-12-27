package com.sdlcpro.springlens.autoconfigure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.repository.transaction.TransactionInfoRepository;
import com.sdlcpro.springlens.storage.transaction.InMemoryTransactionInfoRepository;
import com.sdlcpro.springlens.storage.transaction.TransactionExecutionInfoPersistenceHandler;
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
@ConditionalOnClass({InMemoryTransactionInfoRepository.class})
class TransactionExecutionInfoStorageConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(TransactionInfoRepository.class)
    public TransactionInfoRepository inMemoryTransactionInfoRepository(SpringLensTransactionProperties properties) {
        return new InMemoryTransactionInfoRepository(properties.getMaxEntries());
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean(TransactionInfoRepository.class)
    @ConditionalOnMissingBean(TransactionExecutionInfoPersistenceHandler.class)
    public TransactionExecutionInfoPersistenceHandler transactionExecutionInfoPersistenceHandler(
            TransactionInfoRepository transactionInfoRepository) {
        return new TransactionExecutionInfoPersistenceHandler(transactionInfoRepository);
    }
}
