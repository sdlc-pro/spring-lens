package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;

import javax.sql.DataSource;

@SpringLensInternalComponent
public class DataSourceBeanPostProcessor implements BeanPostProcessor {
    private final ObjectProvider<ConnectionLifecycleListener> connectionLifecycleListenerProvider;
    private final ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider;

    public DataSourceBeanPostProcessor(ObjectProvider<ConnectionLifecycleListener> connectionLifecycleListenerProvider,
                                       ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider) {
        this.connectionLifecycleListenerProvider = connectionLifecycleListenerProvider;
        this.queryExecutionListenerProvider = queryExecutionListenerProvider;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DataSource dataSource && !(dataSource instanceof SpringLensDataSource)) {
            return new SpringLensDataSource(
                    dataSource,
                    this.connectionLifecycleListenerProvider,
                    this.queryExecutionListenerProvider
            );
        }

        return bean;
    }
}
