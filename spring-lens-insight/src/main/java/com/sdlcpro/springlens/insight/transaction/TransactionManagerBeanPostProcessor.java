package com.sdlcpro.springlens.insight.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;

@SpringLensInternalComponent
public class TransactionManagerBeanPostProcessor implements BeanPostProcessor {
    private final ObjectProvider<TransactionPhaseListener> transactionPhoneListenerProvider;

    public TransactionManagerBeanPostProcessor(
            ObjectProvider<TransactionPhaseListener> transactionPhoneListenerProvider) {
        this.transactionPhoneListenerProvider = transactionPhoneListenerProvider;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof PlatformTransactionManager transactionManager &&
                !(transactionManager instanceof TransactionManagerInterceptor)) {
            return new TransactionManagerInterceptor(transactionManager, this.transactionPhoneListenerProvider);
        }

        return bean;
    }
}
