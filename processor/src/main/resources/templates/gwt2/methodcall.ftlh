<#if accessor??>
    ${accessor?no_esc};
<#else>
    instance.${name}(<#if args??>${args}</#if>);
</#if>
