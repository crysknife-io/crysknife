package ${package};

import java.util.function.BiConsumer;
import java.util.function.Supplier;
import jakarta.inject.Provider;

import io.crysknife.client.SyncBeanDef;
import io.crysknife.client.internal.BeanFactory;
import io.crysknife.client.BeanManager;
import io.crysknife.client.InstanceFactory;


import java.util.function.BiFunction;
import io.crysknife.client.internal.proxy.Interceptor;


<#list imports as import>
import ${import};
</#list>

public class ${bean}Bootstrap {


    private Interceptor interceptor;


    private final BeanManager beanManager = io.crysknife.client.BeanManagerImpl.get();

<#if fields?? && fields?size != 0>
    <#list fields as call>
    ${call?no_esc}
    </#list>
</#if>

<#if deps?? && deps?size != 0>
    <#list deps as dep>
    private final Supplier<InstanceFactory<${dep.fqdn}>> ${dep.fieldName} = ${dep.call?no_esc};
    </#list>
</#if>

    private ${package}.${bean} instance;

    public void doInitInstance(${bean} instance) {
<#list doInitInstance as call>
    ${call?no_esc}
</#list>
<#if postConstruct?? && postConstruct?size != 0>
    <#list postConstruct as call>
        ${call?no_esc};
    </#list>
</#if>
    }

    ${bean}Bootstrap(${bean} application) {
        this.instance = application;
    }

    void initialize() {

        initInterceptors();

        runOnStartup();
        doInitInstance(instance);
    }

    private void runOnStartup() {
<#if onStartup?? && onStartup?size != 0>
    <#list onStartup as bean>
        beanManager.lookupBean(${bean}.class).getInstance();
    </#list>
</#if>
    }


    private void initInterceptors() {
        this.interceptor = new Interceptor(instance);
        instance = interceptor.getProxy();
<#list fieldInterceptors as call>
        ${call?no_esc}
</#list>
    }



    /** The bootstrap's own trap: the application bean has no factory to record dependencies. */
    public final class Gwt2OnFieldAccessed implements BiFunction<Object, String, Object> {

        private final Supplier<InstanceFactory> supplier;
        private final java.util.function.Function<Object, Object> getter;
        private final BiConsumer<Object, Object> setter;

        public Gwt2OnFieldAccessed(${bean}Bootstrap appbootstrap, Object owner, Supplier<InstanceFactory> supplier,
                java.util.function.Function<Object, Object> getter, BiConsumer<Object, Object> setter) {
            this.supplier = supplier;
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        public Object apply(Object o, String propertyKey) {
            if (getter.apply(o) == null) {
              setter.accept(o, supplier.get().getInstance());
            }
            return getter.apply(o);
       }
    }

}
