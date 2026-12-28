package com.sdlcpro.springlens.autoconfigure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.transaction.TransactionManagerBeanPostProcessor;
import com.sdlcpro.springlens.insight.transaction.TransactionPhaseListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
class TransactionManagerInterceptorConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public TransactionManagerBeanPostProcessor transactionManagerBeanPostProcessor(
            ObjectProvider<TransactionPhaseListener> transactionPhoneListenerProvider
    ) {
        return new TransactionManagerBeanPostProcessor(transactionPhoneListenerProvider);
    }
}
