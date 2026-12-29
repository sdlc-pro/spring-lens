package com.sdlcpro.springlens.listener.bean;

import com.sdlcpro.springlens.model.bean.definition.BeanDefinitionInfo;

@FunctionalInterface
public interface BeanDefinitionInfoCollectionListener {
    /**
     * Callback method triggered when BeanDefinitionInfo is collected.
     *
     * @param beanDefinitionInfo the collected bean bean-definition metadata
     */
    void onBeanDefinitionInfoCollected(BeanDefinitionInfo beanDefinitionInfo);
}
