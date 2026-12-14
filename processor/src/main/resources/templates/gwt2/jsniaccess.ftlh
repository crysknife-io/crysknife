<#if package?has_content>
package ${package};

</#if>
/**
 * JSNI accessors of members that generated GWT2 code cannot reach from Java.
 */
public final class ${name} {

    private ${name}() {
    }
<#list accessors as accessor>

<#if accessor.unsafeLong>
    @com.google.gwt.core.client.UnsafeNativeLong
</#if>
    public static native ${accessor.returnType} ${accessor.name}(${accessor.parameters?no_esc}) /*-{
        ${accessor.body?no_esc}
    }-*/;
</#list>
}
