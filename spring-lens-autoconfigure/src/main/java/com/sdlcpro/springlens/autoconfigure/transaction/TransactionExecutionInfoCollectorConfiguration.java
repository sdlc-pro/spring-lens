package com.sdlcpro.springlens.autoconfigure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.transaction.TransactionInfoCollector;
import com.sdlcpro.springlens.listener.transaction.TransactionExecutionInfoListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
class TransactionExecutionInfoCollectorConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public TransactionInfoCollector transactionInfoCollector(
            ObjectProvider<TransactionExecutionInfoListener> transactionInfoCollectListenerProvider) {
        return new TransactionInfoCollector(transactionInfoCollectListenerProvider);
    }
}
