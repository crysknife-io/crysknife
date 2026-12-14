    /**
     * Runs the interceptors of the intercepted methods of the bean. Until its constructor has
     * set them, while the bean's constructor runs, the methods are not intercepted.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static final class ${name}${typeParameters?no_esc} extends ${superclass?no_esc} {

<#list interceptors as type, field>
        private ${type} ${field};
</#list>
<#if jre>
<#list methods as method>
        private static final java.lang.reflect.Method method${method.index} =
            io.crysknife.client.internal.proxy.JreInvocationContextImpl.method(${method.reflectiveLookup?no_esc});
</#list>
</#if>

        ${name}(<#list interceptors as type, field>${type} ${field}<#sep>, </#list><#list constructorParameters as param>, ${param?no_esc} c${param?index}</#list>) {
            super(<#list constructorParameters as param>c${param?index}<#sep>, </#list>);
<#list interceptors as type, field>
            this.${field} = ${field};
</#list>
        }
<#list methods as method>

        @Override()
        ${method.modifier}${method.typeParameters?no_esc}${method.returnType?no_esc} ${method.name}(${method.parameters?no_esc})${method.thrownTypes?no_esc} {
            if (this.${method.firstInterceptor} == null) {
                <#if !method.isVoid>return </#if>super.${method.name}(${method.arguments});
<#if method.isVoid>
                return;
</#if>
            }
<#if method.rethrown??>
            try {
</#if>
                <#if !method.isVoid>return (${method.returnType?no_esc}) </#if>new io.crysknife.client.internal.proxy.<#if jre>JreInvocationContextImpl<#else>InvocationContextImpl</#if>(this,
                    new Object[] {${method.arguments}},
                    java.util.List.of(${method.chain?no_esc}),
                    ctx -> {
                        <#if !method.isVoid>return </#if>super.${method.name}(${method.contextArguments?no_esc});
<#if method.isVoid>
                        return null;
</#if>
                    }<#if jre>, method${method.index}</#if>).proceed();
<#if method.rethrown??>
            } catch (RuntimeException e) {
                throw e;
<#list method.rethrown as type>
            } catch (${type?no_esc} e) {
                throw e;
</#list>
            } catch (Exception e) {
                ${method.undeclared?no_esc}
            }
</#if>
        }
</#list>
    }
