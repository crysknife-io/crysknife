    /**
     * Runs the interceptors of the intercepted methods of the bean. Until its constructor has
     * set them, while the bean's constructor runs, the methods are not intercepted.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static final class ${name}${typeParameters?no_esc} extends ${superclass?no_esc} {

<#list interceptors as type, field>
        private ${type} ${field};
</#list>

<#list methods?filter(m -> m.intercepted) as method>
        private static final java.lang.reflect.Method method${method.index} =
            io.crysknife.client.internal.proxy.JreInvocationContextImpl.method(${method.reflectiveLookup?no_esc});
</#list>


        ${name}(<#list interceptors as type, field>${type} ${field}<#sep>, </#list><#if interceptors?has_content && constructorParameters?has_content>, </#if><#list constructorParameters as param>${param?no_esc} c${param?index}<#sep>, </#list>) {
            super(<#list constructorParameters as param>c${param?index}<#sep>, </#list>);
<#list interceptors as type, field>
            this.${field} = ${field};
</#list>
        }
<#list methods as method>
<#if method.hooked>

        private ${method.typeParameters?no_esc}${method.returnType?no_esc} ${method.invokeName}(${method.parameters?no_esc})${method.thrownTypes?no_esc} {
<#if method.before?has_content>
            ${method.before?no_esc}
</#if>
<#if method.isVoid>
            super.${method.name}(${method.arguments});
<#if method.after?has_content>
            ${method.after?no_esc}
</#if>
<#else>
            ${method.returnType?no_esc} result = super.${method.name}(${method.arguments});
<#if method.after?has_content>
            ${method.after?no_esc}
</#if>
            return result;
</#if>
        }
</#if>

        @Override()
        ${method.modifier}${method.typeParameters?no_esc}${method.returnType?no_esc} ${method.name}(${method.parameters?no_esc})${method.thrownTypes?no_esc} {
<#if !method.intercepted>
            <#if !method.isVoid>return </#if>${method.target}(${method.arguments});
<#else>
            if (this.${method.firstInterceptor} == null) {
                <#if !method.isVoid>return </#if>${method.target}(${method.arguments});
<#if method.isVoid>
                return;
</#if>
            }
<#if method.rethrown??>
            try {
</#if>
                <#if !method.isVoid>return (${method.returnType?no_esc}) </#if>new io.crysknife.client.internal.proxy.JreInvocationContextImpl(this,
                    new Object[] {${method.arguments}},
                    java.util.List.of(${method.chain?no_esc}),
                    ctx -> {
                        <#if !method.isVoid>return </#if>${method.target}(${method.contextArguments?no_esc});
<#if method.isVoid>
                        return null;
</#if>
                    }, method${method.index}).proceed();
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
</#if>
        }
</#list>
    }
