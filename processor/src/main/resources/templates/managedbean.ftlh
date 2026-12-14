package ${package};

import java.lang.annotation.Annotation;
import java.util.function.Supplier;
import java.util.Set;
import java.util.Collections;
import java.util.IdentityHashMap;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Provider;

import io.crysknife.client.BeanManager;
import io.crysknife.client.Reflect;
import io.crysknife.client.SyncBeanDef;
import io.crysknife.client.InstanceFactory;
import io.crysknife.client.internal.InstanceImpl;
import io.crysknife.client.internal.ManagedInstanceImpl;
import io.crysknife.client.internal.BeanFactory;
import io.crysknife.client.internal.proxy.OnFieldAccessed;
import io.crysknife.client.internal.QualifierUtil;

<#if !jre>
import io.crysknife.client.internal.proxy.Interceptor;
import io.crysknife.client.internal.proxy.OnFieldAccessed;
import io.crysknife.client.Reflect;
</#if>

<#list imports as import>
import ${import};
</#list>

@SuppressWarnings({"unchecked", "rawtypes"})
public class ${clazz}_Factory extends <#if isProxy>Proxy</#if>BeanFactory<${bean}> {

    <#list fields as call>
    ${call?no_esc}
    </#list>

    <#list deps as dep>
    private final Supplier<InstanceFactory<${dep.fqdn}>> ${dep.fieldName} = ${dep.call?no_esc};
    </#list>

<#if isProxy>
    /**
     * Creates the proxy handed out while the cycle is resolved. It forwards calls, and in J2CL
     * field access, to the bean created and initialized by {@link #initDelegate()}.
     */
<#if !jre>
    private io.crysknife.client.internal.proxy.FieldForwardingProxy proxyFields;

</#if>
    @Override()
    public ${bean} createInstance() {
    <#if !jre>
        proxyFields = new io.crysknife.client.internal.proxy.FieldForwardingProxy(new Proxy${bean}());
        instance = proxyFields.getProxy();
    <#else>
        instance = new Proxy${bean}();
    </#if>
        return (${bean}) instance;
    }

    private void initDelegate() {
        Set<Object> deps = Collections.newSetFromMap(new IdentityHashMap<>());
    <#if !jre>
        final Interceptor interceptor = new Interceptor(new ${bean}(<#if constructorParams??>${constructorParams?no_esc}</#if>));
        ${bean} instance = interceptor.getProxy();
        <#list fieldInterceptors as call>
        ${call?no_esc};
        </#list>
        <#list methodInterceptors![] as call>
        ${call?no_esc};
        </#list>
    <#else>
        ${bean} instance = new ${bean}(<#if constructorParams??>${constructorParams?no_esc}</#if>);
        <#list interceptorInstances![] as call>
        ${call?no_esc};
        </#list>
    </#if>
        ((Proxy${bean}) this.instance).setInstance(instance);
    <#if !jre>
        proxyFields.setDelegate(instance);
    </#if>
        addDependencyConstructor(instance, deps);
        deps.clear();
    <#list doCreateInstance as call>
        ${call?no_esc};
    </#list>
        doInitInstance(instance);
    }
<#else>
    @Override()
    public ${bean} createInstance() {
        Set<Object> deps = Collections.newSetFromMap(new IdentityHashMap<>());
    <#if !jre>
        <#if isDependent>
        final Interceptor interceptor = new Interceptor(new ${bean}(<#if constructorParams??>${constructorParams?no_esc}</#if>));
        <#else>
        <#if isProxy>
        final Interceptor interceptor = new Interceptor(new Proxy${bean}());
        <#else>
        if (this.instance != null) {
            return (${bean}) instance;
        }
        final Interceptor interceptor = new Interceptor(new ${bean}(<#if constructorParams??>${constructorParams?no_esc}</#if>));
        </#if>
    </#if>
        <#if isDependent>${bean} </#if>instance = interceptor.getProxy();
        <#list fieldInterceptors as call>
        ${call?no_esc};
        </#list>
        <#list methodInterceptors![] as call>
        ${call?no_esc};
        </#list>
    <#else>

  <#if isDependent>
      ${bean} instance = new ${bean}(<#if constructorParams??>${constructorParams?no_esc}</#if>);
  <#else>
    <#if isProxy>
        instance = new Proxy${bean}();
    <#else>
        if (this.instance != null) {
          return (${bean}) instance;
        }
        instance = new ${bean}(<#if constructorParams??>${constructorParams?no_esc}</#if>);
    </#if>
  </#if>
  <#list interceptorInstances![] as call>
        ${call?no_esc};
  </#list>
</#if>
        addDependencyConstructor(instance, deps);
        deps.clear();
    <#list doCreateInstance as call>
        ${call?no_esc};
    </#list>
        return (${bean}) instance;
    }
</#if>

    @Override()
    public void doInitInstance(${bean} instance) {
<#list doInitInstance as call>
        ${call?no_esc}
</#list>
<#list postConstruct as call>
    ${call?no_esc}
</#list>
    }
<#if isDependent>
    @Override()
    public ${bean} getInstance() {
        ${bean} instance = createInstanceInternal();
        initInstance(instance);
        return instance;
    }
<#else>
    @Override()
    public ${bean} getInstance() {
        <#if isProxy>
        if (instance == null) {
          createInstanceInternal();
          initDelegate();
        }
        <#else>
        if (instance != null) {
            return (${bean}) instance;
        }
        ${bean} instance = createInstanceInternal();
        initInstance(instance);
        </#if>
        return instance;
    }

</#if>

<#if preDestroy??>
    @Override()
    protected void onDestroy(${bean} instance) {
    <#list preDestroy as call>
        ${call?no_esc}
    </#list>
    }
</#if>

    public ${clazz}_Factory(BeanManager beanManager) {
        super(beanManager);
        <#list factoryConstructor as call>
        ${call?no_esc}
        </#list>
    }

<#if !jre>
    <#if privateMethods?? && privateMethods?size != 0>
    @JsType(isNative=true, namespace="${package}", name="${bean}")
    public static class ${bean}Proxy {
        <#list privateMethods as mangle>
            @JsProperty(name="${mangle}")
            public Function ${mangle};
        </#list>
    }
    </#if>


</#if>

}
