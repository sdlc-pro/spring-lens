package com.sdlcpro.springlens.insight.bean;

import com.sdlcpro.springlens.insight.support.matcher.CollectionContainsMatcher;
import com.sdlcpro.springlens.model.bean.BeanRole;
import com.sdlcpro.springlens.util.DefensiveCopies;

import java.util.Set;

public class BeanRoleMatcher<T extends BeanRoleProvider> extends CollectionContainsMatcher<T, BeanRole> {

    public BeanRoleMatcher(Set<BeanRole> beanRoles) {
        super(DefensiveCopies.immutableEnumSetOrEmpty(beanRoles));
    }


    @Override
    protected BeanRole getProvidedValue(T context) {
        return context.getBeanRole();
    }
}
