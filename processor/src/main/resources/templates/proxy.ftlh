final class Proxy${bean} extends ${bean} implements io.crysknife.client.internal.proxy.CircularDependencyProxy<${bean}> {

    private Proxy${bean}() {
        super(<#if constructorParams??>${nullConstructorParams?no_esc}</#if>);
    }

    private ${bean} instance;


<#if methods?? && methods?size != 0>
    <#list methods as method>
    public ${method.typeParameters?no_esc}${method.returnType?no_esc} ${method.name}(${method.parameters?no_esc})${method.thrownTypes?no_esc} {
        <#if method.isVoid>
            this.instance.${method.name}(${method.parametersNames});
        <#else>
            return this.instance.${method.name}(${method.parametersNames});
        </#if>
    }
    </#list>
</#if>

<#if delegateEquals>
    @Override()
    public boolean equals(Object obj) {
        if (obj instanceof io.crysknife.client.internal.proxy.CircularDependencyProxy) {
            obj = ((io.crysknife.client.internal.proxy.CircularDependencyProxy<?>) obj).unwrap();
        }
        return this.instance.equals(obj);
    }

    @Override()
    public int hashCode() {
        return this.instance.hashCode();
    }

</#if>
    @Override()
    public ${bean} unwrap() {
        return instance;
    }

    @Override()
    public void setInstance(${bean} delegate) {
     instance = delegate;
    }
}

    private void initDelegate() {
        Set<Object> deps = Collections.newSetFromMap(new IdentityHashMap<>());
        <#if jre>
        ${bean} delegate = new ${bean}(<#if constructorParams??>${constructorParams}</#if>);
        <#else>
        Interceptor interceptor = new Interceptor(new ${bean}(<#if constructorParams??>${constructorParams}</#if>));
        ${bean} delegate = interceptor.getProxy();
        </#if>

        ((Proxy${bean}) instance).setInstance(delegate);
        addDependencyConstructor(delegate, deps);
        deps.clear();
        doInitInstance(delegate);
    }

    @Override
    public void dependantBeanReady(Class clazz) {

    }
