<#if private>
    ((elemental2.core.Function) elemental2.core.Reflect.get(instance, io.crysknife.client.Reflect.objectProperty("${name?no_esc}", instance))).bind(instance<#if args??>, ${args}</#if>).call();
<#else>
    instance.${name}(<#if args??>${args}</#if>);
</#if>
